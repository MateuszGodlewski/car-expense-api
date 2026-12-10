package com.carexpense.api.common;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DefaultUserInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public DefaultUserInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.update("""
                INSERT INTO users (id, email, display_name)
                VALUES (?, 'dev@localhost', 'Development User')
                ON CONFLICT (id) DO NOTHING
                """, CurrentUserProvider.DEFAULT_USER_ID);
    }
}