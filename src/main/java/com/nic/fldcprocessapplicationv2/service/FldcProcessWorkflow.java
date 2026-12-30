package com.nic.fldcprocessapplicationv2.service;

import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.AcceptFamilyResponse;

public interface FldcProcessWorkflow {

    AcceptFamilyResponse acceptFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

    // AcceptFamilyResponse rejectFamily(FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress);

    // AcceptFamilyResponse revertFamily(FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress);

    // AcceptFamilyResponse holdUpFamily(FamilyWorkflow request, Integer localBodyCode, Long userId, String ipAddress);

}
