package com.thosem.abiijava.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * One-time compatibility repair for local databases that were originally
 * created with Hibernate ddl-auto before Flyway tracking was introduced.
 * Statements are idempotent and preserve all existing data.
 */
@Component
@Profile("local")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LocalSecuritySchemaRepair implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public LocalSecuritySchemaRepair(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("""
                ALTER TABLE users
                ADD COLUMN IF NOT EXISTS password_change_required
                BOOLEAN NOT NULL DEFAULT FALSE
                """);
        jdbcTemplate.execute("""
                ALTER TABLE users
                ADD COLUMN IF NOT EXISTS temporary_password_expires_at TIMESTAMP
                """);
    }
}
