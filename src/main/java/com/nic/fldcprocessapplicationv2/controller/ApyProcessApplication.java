package com.nic.fldcprocessapplicationv2.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nic.fldcprocessapplicationv2.dto.request.FamilyWorkflow;
import com.nic.fldcprocessapplicationv2.dto.response.AcceptFamilyResponse;
import com.nic.fldcprocessapplicationv2.dto.response.ApiResponse;
import com.nic.fldcprocessapplicationv2.service.FldcProcessWorkflow;
import com.nic.fldcprocessapplicationv2.util.ClientIpUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/workflow/process")
public class ApyProcessApplication {

    private final FldcProcessWorkflow fldcProcessWorkflow;

    public ApyProcessApplication(FldcProcessWorkflow fldcProcessWorkflow) {
        this.fldcProcessWorkflow = fldcProcessWorkflow;
    }

    @PostMapping("/accept-family")
    public ResponseEntity<ApiResponse<AcceptFamilyResponse>> acceptFamily(
            @Valid @RequestBody FamilyWorkflow request,
            HttpServletRequest httpServletRequest) {

        // TODO: Extract created_by_local_body_code and user_id from JWT / SecurityContext
        Integer localBodyCode = null;
        Long userId = null;

        String ipAddress = ClientIpUtil.extractClientIp(httpServletRequest);
        AcceptFamilyResponse data = fldcProcessWorkflow.acceptFamily(
                request, localBodyCode, userId, ipAddress);

        Object displayId = data.app_serial() != null ? data.app_serial() : data.family_id();
        return ResponseEntity.status(HttpStatus.OK)
                .body(ApiResponse.success(
                        HttpStatus.OK,
                        "Family Application Accepted. Family ID: " + displayId,
                        data));
    }
}
