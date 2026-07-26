package com.infy.unitedair.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensures booking status supports all lifecycle values used by staff/admin
 * management without ENUM migration friction.
 */
@Component
public class BookingSchemaConfig implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public BookingSchemaConfig(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute("""
                    ALTER TABLE bookings
                    MODIFY COLUMN status VARCHAR(32) NOT NULL DEFAULT 'CONFIRMED'
                    """);
        } catch (Exception ignored) {
            // Best-effort migration; app can still run if table does not exist yet.
        }
    }
}
