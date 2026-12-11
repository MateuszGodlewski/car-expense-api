package com.carexpense.api.common;

import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class CurrentUserProvider {
    private final JdbcTemplate jdbcTemplate;

    public CurrentUserProvider(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public UUID getCurrentUserId() {
        var authentication = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        var jwt = authentication.getToken();
        var usersByExternalId = jdbcTemplate.query("SELECT id FROM users WHERE external_id = ?",
                (rs, _) -> rs.getObject("id", UUID.class), jwt.getSubject());
        if (!usersByExternalId.isEmpty()) {
            return usersByExternalId.getFirst();
        }

        var usersByEmail = jdbcTemplate.query("SELECT id FROM users WHERE email = ?",
                (rs, _) -> rs.getObject("id", UUID.class), jwt.getClaimAsString("email"));
        if (!usersByEmail.isEmpty()) {
            var userId = usersByEmail.getFirst();
            jdbcTemplate.update("""
                    UPDATE users SET external_id = ?, display_name = ?, updated_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """, jwt.getSubject(), jwt.getClaimAsString("name"), userId);
            return userId;
        }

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