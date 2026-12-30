package com.nic.fldcprocessapplicationv2.service.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.nic.fldcprocessapplicationv2.enums.WorkflowOperationType;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.AffectedMember;
import com.nic.fldcprocessapplicationv2.repository.FldcApplicationWorkflow.FamilySnapshot;
import com.nic.fldcprocessapplicationv2.repository.businesslogic.AcceptRejectInfoLogRepository.AcceptRejectLogEntry;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class WorkflowAuditLogFactory {

    public List<AcceptRejectLogEntry> buildFamilyActionLogs(
            FamilySnapshot family,
            List<AffectedMember> affectedMembers,
            Integer distCode,
            Integer localBodyCode,
            WorkflowOperationType opType,
            Long userId,
            String causeId,
            String remarks,
            String ipAddress,
            boolean includeFamilyLogRow) {

        LocalDateTime now = LocalDateTime.now();
        Integer familyDistCode = resolveDistrictCode(family, distCode);
        int capacity = affectedMembers.size() + (includeFamilyLogRow ? 1 : 0);
        List<AcceptRejectLogEntry> logRows = new ArrayList<>(capacity);

        for (AffectedMember member : affectedMembers) {
            Integer memberDistCode = member.lgdDistrictCode() != null ? member.lgdDistrictCode() : familyDistCode;
            logRows.add(new AcceptRejectLogEntry(
                    family.tmpApplicationId(),
                    memberDistCode,
                    distCode,
                    localBodyCode,
                    opType.name(),
                    userId,
                    causeId,
                    remarks,
                    ipAddress,
                    family.appSerial(),
                    member.familySerial(),
                    family.id(),
                    member.id(),
                    now,
                    now));
        }

        if (includeFamilyLogRow) {
            logRows.add(new AcceptRejectLogEntry(
                    family.tmpApplicationId(),
                    familyDistCode,
                    distCode,
                    localBodyCode,
                    opType.name(),
                    userId,
                    causeId,
                    remarks,
                    ipAddress,
                    family.appSerial(),
                    null,
                    family.id(),
                    null,
                    now,
                    now));
        }

        log.debug("Built {} audit log row(s): op_type={}, family_id={}, member_rows={}, include_family_row={}",
                logRows.size(), opType, family.id(), affectedMembers.size(), includeFamilyLogRow);

        return logRows;
    }

    public Integer resolveDistrictCode(FamilySnapshot family, Integer fallbackDistCode) {
        return family.lgdDistrictCode() != null ? family.lgdDistrictCode() : fallbackDistCode;
    }
}

