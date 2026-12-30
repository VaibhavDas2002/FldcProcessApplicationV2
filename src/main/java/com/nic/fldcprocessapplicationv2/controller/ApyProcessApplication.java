package com.nic.fldcprocessapplicationv2.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.FamilyWorkflowResponse;
import com.nic.fldcprocessapplicationv2.security.CurrentUserContext;
import com.nic.fldcprocessapplicationv2.security.CurrentUserContext.UserClaims;
import com.nic.fldcprocessapplicationv2.service.FldcProcessWorkflow;
import com.nic.fldcprocessapplicationv2.util.ClientIpUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/workflow/process")
public class ApyProcessApplication {

    private final FldcProcessWorkflow fldcProcessWorkflow;
    private final CurrentUserContext currentUserContext;

    public ApyProcessApplication(
            FldcProcessWorkflow fldcProcessWorkflow,
            CurrentUserContext currentUserContext) {
        this.fldcProcessWorkflow = fldcProcessWorkflow;
        this.currentUserContext = currentUserContext;
    }

    @PostMapping("/family-workflow")
    public ResponseEntity<FamilyWorkflowResponse> processFamilyWorkflow(
            @Valid @RequestBody FamilyWorkflow request,
            HttpServletRequest httpServletRequest) {

        UserClaims user = currentUserContext.getCurrentUser();
        String ipAddress = ClientIpUtil.extractClientIp(httpServletRequest);

        log.info("Workflow request received: endpoint={}, workflow_type={}, family_id={}, dist_code={}, user_id={}, local_body_code={}, ip={}",
                httpServletRequest.getRequestURI(),
                request.getWorkflow_type(),
                request.getFamily_id(),
                request.getLgd_district_code(),
                user.userId(),
                user.localBodyCode(),
                ipAddress);

        FamilyWorkflowResponse response = fldcProcessWorkflow.processFamilyWorkflow(
                request, user.localBodyCode(), user.userId(), ipAddress);

        log.info("Workflow request completed: endpoint={}, workflow_type={}, family_id={}, dist_code={}, status={}, http_code={}",
                httpServletRequest.getRequestURI(),
                request.getWorkflow_type(),
                response.family_id(),
                request.getLgd_district_code(),
                response.status(),
                response.http_code());

        return ResponseEntity.status(response.http_code()).body(response);
    }
}
