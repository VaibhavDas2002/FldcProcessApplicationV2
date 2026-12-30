package com.nic.fldcprocessapplicationv2.service;

import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.FamilyWorkflowResponse;

public interface FldcProcessWorkflow {

    FamilyWorkflowResponse processFamilyWorkflow(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

    FamilyWorkflowResponse acceptFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

    FamilyWorkflowResponse heldupFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

    FamilyWorkflowResponse rejectFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

    FamilyWorkflowResponse revertFamily(
            FamilyWorkflow request,
            Integer localBodyCode,
            Long userId,
            String ipAddress);

}
