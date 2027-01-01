package com.sseomple.global.security;

import java.security.Principal;

public record UserPrincipal(Long userId, String sessionId) implements Principal {

    @Override
    public String getName() {
        return userId.toString();
    }
}
