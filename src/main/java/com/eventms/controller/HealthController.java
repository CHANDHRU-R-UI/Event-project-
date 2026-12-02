package com.eventms.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple health-check controller used in Phase 2 to verify that
 * Spring Boot and MySQL are running and reachable.
 */
@RestController
@RequestMapping("/api/public")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("application", "Event Registration & QR Attendance System");
        response.put("status", "UP");
        response.put("timestamp", Instant.now().toString());

        try (Connection connection = dataSource.getConnection()) {
            response.put("database", connection.getMetaData().getDatabaseProductName());
            response.put("databaseStatus", "CONNECTED");
        } catch (Exception ex) {
            response.put("databaseStatus", "DISCONNECTED");
        }

        return ResponseEntity.ok(response);
    }
}

