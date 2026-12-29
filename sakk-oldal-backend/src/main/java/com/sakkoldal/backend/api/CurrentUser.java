package com.sakkoldal.backend.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class CurrentUser {
    private final String clientId;

    CurrentUser(@Value("${SAKK_CLIENT_ID:sakk-frontend}") String clientId) {
        this.clientId = clientId;
    }

    String subject(Jwt jwt) {
        if (jwt.getSubject() == null || !clientId.equals(jwt.getClaimAsString("azp"))
                || !"Bearer".equals(jwt.getClaimAsString("typ")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return jwt.getSubject();
    }
}
