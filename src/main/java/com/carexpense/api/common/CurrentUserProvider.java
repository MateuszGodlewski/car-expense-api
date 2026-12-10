package com.carexpense.api.common;

import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

@Component
public class CurrentUserProvider {
    private final JdbcTemplate jdbcTemplate;

    public CurrentUserProvider(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UUID getCurrentUserId() {
        var authentication = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        var jwt = authentication.getToken();
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (id, external_id, email, display_name)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (external_id) DO UPDATE
                SET email = EXCLUDED.email, display_name = EXCLUDED.display_name, updated_at = CURRENT_TIMESTAMP
                RETURNING id
                """, UUID.class, UUID.randomUUID(), jwt.getSubject(), jwt.getClaimAsString("email"),
                jwt.getClaimAsString("name"));
    }
}