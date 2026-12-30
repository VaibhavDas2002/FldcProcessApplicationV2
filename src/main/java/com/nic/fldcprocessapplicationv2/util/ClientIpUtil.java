package com.nic.fldcprocessapplicationv2.util;

import jakarta.servlet.http.HttpServletRequest;

public class ClientIpUtil {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    private ClientIpUtil() {
    }

    public static String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwardedFor = request.getHeader(X_FORWARDED_FOR);
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
