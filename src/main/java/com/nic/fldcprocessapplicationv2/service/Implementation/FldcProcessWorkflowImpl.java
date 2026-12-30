package com.nic.fldcprocessapplicationv2.service.Implementation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;
import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.AcceptFamilyResponse;
import com.nic.fldcprocessapplicationv2.enums.WorkflowOperationType;
import com.nic.fldcprocessapplicationv2.enums.WorkflowStatus;
import com.nic.fldcprocessapplicationv2.exception.InvalidWorkflowStateException;
import com.nic.fldcprocessapplicationv2.exception.ResourceNotFoundException;
import com.nic.fldcprocessapplicationv2.exception.WorkflowPersistenceException;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.AffectedMember;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.FamilySnapshot;
import com.nic.fldcprocessapplicationv2.repository.businesslogic.AcceptRejectInfoLogRepository;
import com.nic.fldcprocessapplicationv2.repository.businesslogic.AcceptRejectInfoLogRepository.AcceptRejectLogEntry;
import com.nic.fldcprocessapplicationv2.service.FldcProcessWorkflow;
import com.nic.fldcprocessapplicationv2.util.GlobalUpdateCheckHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class FldcProcessWorkflowImpl implements FldcProcessWorkflow {

    private static final List<Integer> ALLOWED_ACCEPT_FAMILY_ROLES = List.of(13, 15, 17);
    private static final int ACCEPTED_ROLE_ID = 18;
    private static final String VERIFIER_TYPE = "verifier";

    private final DataSourceResolver dataSourceResolver;
    private final GlobalUpdateCheckHelper globalUpdateCheckHelper;
    private final FldcApplicationWorkflow fldcApplicationWorkflow;
    private final AcceptRejectInfoLogRepository acceptRejectInfoLogRepository;

    public FldcProcessWorkflowImpl(
            DataSourceResolver dataSourceResolver,
            GlobalUpdateCheckHelper globalUpdateCheckHelper,
            FldcApplicationWorkflow fldcApplicationWorkflow,
            AcceptRejectInfoLogRepository acceptRejectInfoLogRepository) {
        this.dataSourceResolver = dataSourceResolver;
        this.globalUpdateCheckHelper = globalUpdateCheckHelper;
        this.fldcApplicationWorkflow = fldcApplicationWorkflow;
        this.acceptRejectInfoLogRepository = acceptRejectInfoLogRepository;
    }

    @Override
    public AcceptFamilyResponse acceptFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress) {

        return executeFamilyTransition(
                request,
                localBodyCode,
                userId,
                ipAddress,
                ALLOWED_ACCEPT_FAMILY_ROLES,
                WorkflowStatus.ACCEPTED,
                ACCEPTED_ROLE_ID,
                WorkflowOperationType.ACCEPT_FAMILY);
    }

    private AcceptFamilyResponse executeFamilyTransition(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress,
            List<Integer> allowedRoles,
            WorkflowStatus targetStatus,
            int targetRoleId,
            WorkflowOperationType opType) {

        UUID familyId = request.getFamily_id();
        Integer distCode = request.getLgd_district_code();
        String remarks = request.getRemarks();

        FamilySnapshot family = fldcApplicationWorkflow.snapshotFamilyData(familyId, distCode);
        if (family == null) {
            throw new ResourceNotFoundException("Application not found.");
        }

        boolean isStateValid = globalUpdateCheckHelper.checkingExistingStateFamily(
                OperationType.READ,
                familyId,
                null,
                allowedRoles,
                distCode,
                localBodyCode);

        if (!isStateValid) {
            throw new InvalidWorkflowStateException("Application is not available for verification");
        }

        TransactionTemplate transactionTemplate = dataSourceResolver.getWriteTransactionTemplate(distCode);

        AcceptFamilyResponse response = transactionTemplate.execute(status -> {
            // Atomic role guard prevents concurrent double-processing
            int familyUpdated = fldcApplicationWorkflow.updateFamilyStatus(
                    familyId,
                    distCode,
                    localBodyCode,
                    allowedRoles,
                    targetStatus.getValue(),
                    targetRoleId);

            if (familyUpdated == 0) {
                status.setRollbackOnly();
                throw new InvalidWorkflowStateException("Application is not available for verification");
            }

            // Single atomic UPDATE ... RETURNING on WRITE datasource (no replica lag)
            List<AffectedMember> affectedMembers = fldcApplicationWorkflow
                    .updateFamilyMembersStatusReturning(
                            familyId,
                            distCode,
                            localBodyCode,
                            targetStatus.getValue(),
                            targetRoleId);

            List<AcceptRejectLogEntry> logRows = buildLogEntries(
                    family, affectedMembers, distCode, localBodyCode, opType, userId, remarks, ipAddress);

            boolean isLogSaved = acceptRejectInfoLogRepository.insertLogRows(distCode, logRows);
            if (!isLogSaved) {
                status.setRollbackOnly();
                throw new WorkflowPersistenceException("Failed to save workflow audit log.");
            }

            return new AcceptFamilyResponse(
                    familyId,
                    family.appSerial(),
                    VERIFIER_TYPE,
                    affectedMembers.size());
        });

        log.info("Workflow {} completed for family_id={}, dist_code={}, affected_members={}, user_id={}",
                opType, familyId, distCode, response != null ? response.affected_member_count() : 0, userId);

        return response;
    }

    private List<AcceptRejectLogEntry> buildLogEntries(
            FamilySnapshot family,
            List<AffectedMember> affectedMembers,
            Integer distCode,
            Integer localBodyCode,
            WorkflowOperationType opType,
            Long userId,
            String remarks,
            String ipAddress) {

        LocalDateTime now = LocalDateTime.now();
        Integer familyDistrictCode = family.lgdDistrictCode() != null ? family.lgdDistrictCode() : distCode;
        List<AcceptRejectLogEntry> logRows = new ArrayList<>(affectedMembers.size() + 1);

        // Log per-member rows for batch member update
        for (AffectedMember member : affectedMembers) {
            Integer memberDistCode = member.lgdDistrictCode() != null ? member.lgdDistrictCode() : familyDistrictCode;
            logRows.add(new AcceptRejectLogEntry(
                    family.tmpApplicationId(),
                    memberDistCode,
                    distCode,
                    localBodyCode,
                    opType.name(),
                    userId,
                    remarks,
                    ipAddress,
                    family.appSerial(),
                    member.familySerial(),
                    family.id(),
                    member.id(),
                    now,
                    now));
        }

        // Log family-level row
        logRows.add(new AcceptRejectLogEntry(
                family.tmpApplicationId(),
                familyDistrictCode,
                distCode,
                localBodyCode,
                opType.name(),
                userId,
                remarks,
                ipAddress,
                family.appSerial(),
                null,
                family.id(),
                null,
                now,
                now));

        return logRows;
    }
}
