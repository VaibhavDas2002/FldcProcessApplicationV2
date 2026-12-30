package com.nic.fldcprocessapplicationv2.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record FamilyWorkflowResponse(
        boolean status,
        int http_code,
        String message,
        String app_id,
        UUID family_id,
        LocalDateTime timestamp) {
}
