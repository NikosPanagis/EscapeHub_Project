package com.ihu.escapehub;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Κοινή ρύθμιση για integration tests: σηκώνει προσωρινή PostgreSQL 16 σε Docker.
 * Χρήση σε test: @SpringBootTest + @Import(TestcontainersConfiguration.class)
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:16");   // ίδια έκδοση με το compose.yaml
    }
}