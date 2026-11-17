package com.boardinghousefinder.controller;

import com.boardinghousefinder.service.HealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(value = "/api/health", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    /** GET /api/health/firestore  ->  200 when Firestore answers, 503 otherwise. Public. */
    @GetMapping("/firestore")
    public ResponseEntity<Map<String, Object>> firestore() {
        Map<String, Object> body = healthService.checkDatabase();
        boolean up = "UP".equals(body.get("status"));
        return up ? ResponseEntity.ok(body) : ResponseEntity.status(503).body(body);
    }
}
