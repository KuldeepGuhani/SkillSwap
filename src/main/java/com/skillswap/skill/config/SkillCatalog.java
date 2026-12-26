package com.skillswap.skill.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SkillCatalog implements CommandLineRunner {
    private final JdbcTemplate jdbc;

    public SkillCatalog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        jdbc.update("""
                INSERT INTO skills (name)
                VALUES ('Java'), ('React'), ('Python'), ('Spring Boot'),
                       ('JavaScript'), ('SQL'), ('Photography'), ('Guitar')
                ON CONFLICT (name) DO NOTHING
                """);
    }
}
