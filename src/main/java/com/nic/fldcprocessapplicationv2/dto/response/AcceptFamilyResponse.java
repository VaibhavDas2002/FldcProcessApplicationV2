package com.nic.fldcprocessapplicationv2.dto.response;

import java.util.UUID;

public record AcceptFamilyResponse(
        UUID family_id,
        Object app_serial,
        String type,
        int affected_member_count) {
}
