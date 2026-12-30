package com.nic.fldcprocessapplicationv2.service.Implementation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.nic.fldcprocessapplicationv2.config.DataSourceResolver;
import com.nic.fldcprocessapplicationv2.config.DataSourceResolver.OperationType;
import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.FamilyWorkflowResponse;
import com.nic.fldcprocessapplicationv2.enums.WorkflowOperationType;
import com.nic.fldcprocessapplicationv2.enums.WorkflowStatus;
import com.nic.fldcprocessapplicationv2.exception.InvalidWorkflowStateException;
import com.nic.fldcprocessapplicationv2.exception.ResourceNotFoundException;
import com.nic.fldcprocessapplicationv2.exception.WorkflowPersistenceException;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.AffectedMember;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.FamilySnapshot;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.FamilyTransitionFields;
import com.nic.fldcprocessapplicationv2.repository.businesslogic.AcceptRejectInfoLogRepository;
import com.nic.fldcprocessapplicationv2.repository.businesslogic.AcceptRejectInfoLogRepository.AcceptRejectLogEntry;
import com.nic.fldcprocessapplicationv2.service.FldcProcessWorkflow;
import com.nic.fldcprocessapplicationv2.service.support.WorkflowAuditLogFactory;
import com.nic.fldcprocessapplicationv2.util.EnquiryReasonMaster;
import com.nic.fldcprocessapplicationv2.util.GlobalUpdateCheckHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class FldcProcessWorkflowImpl implements FldcProcessWorkflow {

    private static final List<Integer> ALLOWED_ACCEPT_REJECT_ROLES = List.of(13, 15, 17);
    private static final List<Integer> ALLOWED_HELDUP_REVERT_ROLES = List.of(13, 15);

    private static final int ACCEPTED_ROLE_ID = 18;
    private static final int HELDUP_ROLE_ID = 17;
    private static final int REJECTED_ROLE_ID = -100;
    private static final int REVERT_CITIZEN_ROLE_ID = 6;
    private static final int REVERT_OFFICE_ROLE_ID = 8;
    private static final int REVERT_DETAIL_STATUS = 99;
    private static final int HELDUP_MIN_REMARKS_LENGTH = 15;

    private record TransitionSpec(
            List<Integer> allowedRoles,
            FamilyTransitionFields fields,
            WorkflowOperationType opType,
            String causeId,
            String remarks,
            boolean includeFamilyLogRow,
            String successMessagePrefix) {
    }

    private final DataSourceResolver dataSourceResolver;
    private final GlobalUpdateCheckHelper globalUpdateCheckHelper;
    private final FldcApplicationWorkflow fldcApplicationWorkflow;
    private final AcceptRejectInfoLogRepository acceptRejectInfoLogRepository;
    private final WorkflowAuditLogFactory auditLogFactory;

    public FldcProcessWorkflowImpl(
            DataSourceResolver dataSourceResolver,
            GlobalUpdateCheckHelper globalUpdateCheckHelper,
            FldcApplicationWorkflow fldcApplicationWorkflow,
            AcceptRejectInfoLogRepository acceptRejectInfoLogRepository,
            WorkflowAuditLogFactory auditLogFactory) {
        this.dataSourceResolver = dataSourceResolver;
        this.globalUpdateCheckHelper = globalUpdateCheckHelper;
        this.fldcApplicationWorkflow = fldcApplicationWorkflow;
        this.acceptRejectInfoLogRepository = acceptRejectInfoLogRepository;
        this.auditLogFactory = auditLogFactory;
    }

    @Override
    public FamilyWorkflowResponse processFamilyWorkflow(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress) {

        String rawWorkflowType = request.getWorkflow_type();
        if (rawWorkflowType == null || rawWorkflowType.isBlank()) {
            log.warn("Missing workflow_type for family_id={}, dist_code={}",
                    request.getFamily_id(), request.getLgd_district_code());
            throw new IllegalArgumentException("workflow_type is required");
        }

        String workflowType = rawWorkflowType.trim().toUpperCase();
        log.debug("Routing family workflow: workflow_type={}, family_id={}, dist_code={}",
                workflowType, request.getFamily_id(), request.getLgd_district_code());

        return switch (workflowType) {
            case "ACCEPT_FAMILY" -> acceptFamily(request, localBodyCode, userId, ipAddress);
            case "REJECT_FAMILY" -> rejectFamily(request, localBodyCode, userId, ipAddress);
            case "REVERT_FAMILY" -> revertFamily(request, localBodyCode, userId, ipAddress);
            case "HOLDUP_V_FAMILY" -> heldupFamily(request, localBodyCode, userId, ipAddress);
            default -> {
                log.warn("Unsupported workflow_type={} for family_id={}, dist_code={}",
                        workflowType, request.getFamily_id(), request.getLgd_district_code());
                throw new IllegalArgumentException("Unsupported workflow_type: " + workflowType);
            }
        };
    }

    @Override
    public FamilyWorkflowResponse acceptFamily(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress) {

        TransitionSpec spec = new TransitionSpec(
                ALLOWED_ACCEPT_REJECT_ROLES,
                new FamilyTransitionFields(WorkflowStatus.ACCEPTED.getValue(), ACCEPTED_ROLE_ID, null, false, null),
                WorkflowOperationType.ACCEPT_FAMILY,
                null,
                request.getRemarks(),
                true,
                "Family Application Accepted. Application ID : ");

        return executeTransition(request, localBodyCode, userId, ipAddress, spec);
    }

    @Override
    public FamilyWorkflowResponse heldupFamily(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress) {

        String remarks = request.getRemarks() != null ? request.getRemarks().trim() : "";
        if (remarks.length() < HELDUP_MIN_REMARKS_LENGTH) {
            log.warn("Held-up rejected due to short remarks: family_id={}, dist_code={}, remarks_length={}",
                    request.getFamily_id(), request.getLgd_district_code(), remarks.length());
            throw new IllegalArgumentException("Enter Valid Remarks. Minimum 15 Characters");
        }

        // TODO: Add isAsapHoldActionRestrictedForRequest check when queue restriction config is ported

        TransitionSpec spec = new TransitionSpec(
                ALLOWED_HELDUP_REVERT_ROLES,
                new FamilyTransitionFields(WorkflowStatus.HELDUP_V.getValue(), HELDUP_ROLE_ID, remarks, false, null),
                WorkflowOperationType.HELDUP_V,
                null,
                remarks,
                true,
                "Family Application Heldup. Application ID : ");

        return executeTransition(request, localBodyCode, userId, ipAddress, spec);
    }

    @Override
    public FamilyWorkflowResponse rejectFamily(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress) {

        String causeId = requireCauseId(request);
        String remarks = resolveCauseRemarks(
                causeId,
                EnquiryReasonMaster.REJECT_OTHER_CODE,
                request.getRemarks(),
                EnquiryReasonMaster::getRejectReason);

        // PHP rejectFamily logs per-member rows only (no family-level row)
        TransitionSpec spec = new TransitionSpec(
                ALLOWED_ACCEPT_REJECT_ROLES,
                new FamilyTransitionFields(WorkflowStatus.REJECTED.getValue(), REJECTED_ROLE_ID, null, true, null),
                WorkflowOperationType.REJECT_FAMILY,
                causeId,
                remarks,
                false,
                "Family Application Rejected. Application ID : ");

        return executeTransition(request, localBodyCode, userId, ipAddress, spec);
    }

    @Override
    public FamilyWorkflowResponse revertFamily(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress) {

        String causeId = requireCauseId(request);
        String remarks = resolveCauseRemarks(
                causeId,
                EnquiryReasonMaster.REVERT_OTHER_CODE,
                request.getRemarks(),
                EnquiryReasonMaster::getRevertReason);

        // TODO: Add isAsapHoldActionRestrictedForRequest check when queue restriction config is ported

        FamilySnapshot family = loadAndValidateFamily(
                request.getFamily_id(), request.getLgd_district_code(), localBodyCode, ALLOWED_HELDUP_REVERT_ROLES);

        String createMode = family.createMode() != null ? family.createMode().trim().toLowerCase() : "";
        int revertRoleId = "c".equals(createMode) ? REVERT_CITIZEN_ROLE_ID : REVERT_OFFICE_ROLE_ID;

        log.debug("Resolved revert target role: family_id={}, create_mode={}, target_role_id={}",
                family.id(), createMode, revertRoleId);

        TransitionSpec spec = new TransitionSpec(
                ALLOWED_HELDUP_REVERT_ROLES,
                new FamilyTransitionFields(
                        WorkflowStatus.REVERTED.getValue(), revertRoleId, null, true, REVERT_DETAIL_STATUS),
                WorkflowOperationType.REVERT_FAMILY,
                causeId,
                remarks,
                true,
                "Family Application Reverted to Operator. Application ID : ");

        return commitTransition(family, request.getLgd_district_code(), localBodyCode, userId, ipAddress, spec);
    }

    private FamilyWorkflowResponse executeTransition(
            FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress, TransitionSpec spec) {

        FamilySnapshot family = loadAndValidateFamily(
                request.getFamily_id(), request.getLgd_district_code(), localBodyCode, spec.allowedRoles());

        return commitTransition(family, request.getLgd_district_code(), localBodyCode, userId, ipAddress, spec);
    }

    private FamilySnapshot loadAndValidateFamily(
            UUID familyId, Integer distCode, Integer localBodyCode, List<Integer> allowedRoles) {

        FamilySnapshot family = fldcApplicationWorkflow.snapshotFamilyData(familyId, distCode);
        if (family == null) {
            log.warn("Family not found: family_id={}, dist_code={}", familyId, distCode);
            throw new ResourceNotFoundException("Application not found.");
        }

        boolean isStateValid = globalUpdateCheckHelper.checkingExistingStateFamily(
                OperationType.READ, familyId, null, allowedRoles, distCode, localBodyCode);

        if (!isStateValid) {
            log.warn("Family state invalid for transition: family_id={}, dist_code={}, current_role={}, allowed_roles={}, local_body_code={}",
                    familyId, distCode, family.nextLevelRoleId(), allowedRoles, localBodyCode);
            throw new InvalidWorkflowStateException("Application is not available for verification");
        }

        return family;
    }

    private FamilyWorkflowResponse commitTransition(
            FamilySnapshot family, Integer distCode, Integer localBodyCode,
            Long userId, String ipAddress, TransitionSpec spec) {

        UUID familyId = family.id();
        TransactionTemplate transactionTemplate = dataSourceResolver.getWriteTransactionTemplate(distCode);

        FamilyWorkflowResponse response = transactionTemplate.execute(status -> {
            log.debug("Starting transaction for op_type={}, family_id={}, dist_code={}, target_role_id={}",
                    spec.opType(), familyId, distCode, spec.fields().targetRoleId());

            // Atomic role guard prevents concurrent double-processing
            int familyUpdated = fldcApplicationWorkflow.updateFamilyStatus(
                    familyId, distCode, localBodyCode, spec.allowedRoles(), spec.fields());

            if (familyUpdated == 0) {
                log.warn("Concurrent state change or no matching row for op_type={}, family_id={}, dist_code={}, allowed_roles={}; rolling back",
                        spec.opType(), familyId, distCode, spec.allowedRoles());
                status.setRollbackOnly();
                throw new InvalidWorkflowStateException("Application is not available for verification");
            }

            // Single atomic UPDATE ... RETURNING on WRITE datasource (no replica lag)
            List<AffectedMember> affectedMembers = fldcApplicationWorkflow.updateFamilyMembersStatusReturning(
                    familyId, distCode, localBodyCode, spec.fields());

            List<AcceptRejectLogEntry> logRows = auditLogFactory.buildFamilyActionLogs(
                    family,
                    affectedMembers,
                    distCode,
                    localBodyCode,
                    spec.opType(),
                    userId,
                    spec.causeId(),
                    spec.remarks(),
                    ipAddress,
                    spec.includeFamilyLogRow());

            if (!acceptRejectInfoLogRepository.insertLogRows(distCode, logRows)) {
                log.error("Audit log insert failed for op_type={}, family_id={}, dist_code={}, log_count={}; rolling back",
                        spec.opType(), familyId, distCode, logRows.size());
                status.setRollbackOnly();
                throw new WorkflowPersistenceException("Failed to save workflow audit log.");
            }

            Integer familyDistCode = auditLogFactory.resolveDistrictCode(family, distCode);
            String appId = family.appSerial() != null ? String.valueOf(familyDistCode) + family.appSerial() : null;
            Object messageApplicationId = family.appSerial() != null
                    ? familyDistCode + "." + family.appSerial()
                    : familyId;

            return new FamilyWorkflowResponse(
                    true,
                    200,
                    spec.successMessagePrefix() + messageApplicationId,
                    appId,
                    familyId,
                    LocalDateTime.now());
        });

        log.info("Workflow {} completed for family_id={}, app_id={}, dist_code={}, user_id={}",
                spec.opType(), familyId, response != null ? response.app_id() : null, distCode, userId);

        return response;
    }

    private String requireCauseId(FamilyWorkflow request) {
        String causeId = request.getReject_revert_cause_id();
        if (causeId == null || causeId.isBlank()) {
            log.warn("Missing reject_revert_cause_id for family_id={}, dist_code={}",
                    request.getFamily_id(), request.getLgd_district_code());
            throw new IllegalArgumentException("Reject/Revert cause id is required");
        }
        return causeId.trim();
    }

    private String resolveCauseRemarks(
            String causeId,
            String otherCauseCode,
            String rawRemarks,
            UnaryOperator<String> reasonLookup) {

        String mappedReason = reasonLookup.apply(causeId);
        if (mappedReason == null) {
            log.warn("Invalid cause_id provided: cause_id={}", causeId);
            throw new IllegalArgumentException("Invalid reject/revert cause id: " + causeId);
        }

        if (otherCauseCode.equals(causeId)) {
            if (rawRemarks == null || rawRemarks.isBlank()) {
                log.warn("Missing remarks for other cause code={}", otherCauseCode);
                throw new IllegalArgumentException("Remarks is required when cause is " + otherCauseCode);
            }
            return rawRemarks.trim();
        }

        return mappedReason;
    }
}
