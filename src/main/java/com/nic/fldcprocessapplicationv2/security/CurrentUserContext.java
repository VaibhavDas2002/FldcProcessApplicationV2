package com.nic.fldcprocessapplicationv2.security;

import org.springframework.stereotype.Component;

/**
 * Single place to resolve the authenticated user's claims from JWT / SecurityContext.
 * Replace the placeholder return values once JwtService and CustomUserDetailsService are wired.
 */
@Component
public class CurrentUserContext {

    public record UserClaims(Integer localBodyCode, Long userId) {
    }

    public UserClaims getCurrentUser() {
        // TODO: Extract created_by_local_body_code and user_id from JWT / SecurityContextHolder
        return new UserClaims(null, null);
    }
}

