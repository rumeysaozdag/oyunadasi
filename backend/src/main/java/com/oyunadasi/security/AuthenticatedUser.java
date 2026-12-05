package com.oyunadasi.security;

import org.springframework.security.core.Authentication;

import java.security.Principal;

public record AuthenticatedUser(
        Long userId,
        String username,
        boolean guest
) implements Principal {

    @Override
    public String getName() {
        return String.valueOf(userId);
    }

    public static AuthenticatedUser from(Principal principal) {
        if (principal instanceof AuthenticatedUser user) {
            return user;
        }
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        return null;
    }
}
