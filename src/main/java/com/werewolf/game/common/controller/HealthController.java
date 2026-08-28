package com.werewolf.game.common.controller;

import com.werewolf.game.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoint for checking server status, uptime, and basic configuration.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @Value("${spring.application.name:werewolf-game}")
    private String applicationName;

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkHealth() {
        Map<String, Object> healthInfo = new LinkedHashMap<>();
        healthInfo.put("status", "UP");
        healthInfo.put("service", applicationName);
        healthInfo.put("message", "Werewolf Game Server is running smoothly");

        return ResponseEntity.ok(ApiResponse.success("Server is healthy", healthInfo));
    }
}
