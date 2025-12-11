package com.healthcheck.controller;

import com.healthcheck.model.ServerCheckResponse;
import com.healthcheck.model.ServerPort;
import com.healthcheck.repository.ServerPortRepository;
import com.healthcheck.service.HealthCheckService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/service")
public class HealthCheckController {

    private static final Logger logger = LoggerFactory.getLogger(HealthCheckController.class);

    @Value("${ofsaa.server.ip:localhost}")
    private String appServerIp;

    @Autowired
    private ServerPortRepository serverPortRepository;

    @Autowired
    private HealthCheckService healthCheckService;

    @GetMapping("/health")
    public ResponseEntity<String> checkServers() {
        logger.info("Received health check request");

        try {
            // Fetch servers from database
            List<ServerPort> serverPorts = serverPortRepository.findPrimaryJavaPorts();

            if (serverPorts.isEmpty()) {
                logger.warn("No ports found in database");
                return ResponseEntity.badRequest().body("No ports found in database");
            }

            logger.info("Processing {} servers from database", serverPorts.size());

            // Check health of each server
            List<ServerCheckResponse> results = healthCheckService.checkServers(serverPorts);

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("total", results.size());
            response.put("results", results);

            long onCount = results.stream().filter(r -> "ON".equals(r.getStatus())).count();
            long offCount = results.stream().filter(r -> "OFF".equals(r.getStatus())).count();
            long errorCount = results.stream().filter(r -> "ERROR".equals(r.getStatus())).count();

            Map<String, Long> summary = new HashMap<>();
            summary.put("on", onCount);
            summary.put("off", offCount);
            summary.put("error", errorCount);
            response.put("summary", summary);

            logger.info("Returning response with {} results", results.size());
//            return ResponseEntity.ok(response);
            if (offCount > 0) {
                return ResponseEntity.status(503).body("FAILED");
            }

            if (errorCount > 0) {
                return ResponseEntity.internalServerError().body("ERROR");
            }
            return ResponseEntity.ok("SUCCESS");
        } catch (Exception e) {
            logger.error("Error during health check: {}", e.getMessage(), e);
//            Map<String, Object> error = new HashMap<>();
//            error.put("error", "Health check failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }

    @GetMapping("/{port}/health")
    public ResponseEntity<String> checkServerByPort(@PathVariable("port") int port) {
        logger.info("Received health check request for port: {}", port);

        try {
            // Validate port
            if (port < 1 || port > 65535) {
                logger.warn("Invalid port number: {}", port);
//                Map<String, Object> error = new HashMap<>();
//                error.put("error", "Invalid port number. Must be between 1 and 65535");
                return ResponseEntity.badRequest().body("Invalid port number. Must be between 1 and 65535");
            }

            // Create ServerPort object với IP từ config
            ServerPort serverPort = new ServerPort(appServerIp, port);
            logger.info("Checking server: {}:{}", appServerIp, port);

            // Check health
            List<ServerCheckResponse> results = healthCheckService.checkServers(Arrays.asList(serverPort));

            if (results.isEmpty()) {
//                Map<String, Object> error = new HashMap<>();
//                error.put("error", "Failed to check server");
                return ResponseEntity.internalServerError().body("Failed to check server");
            }

            ServerCheckResponse result = results.get(0);

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("serverIp", result.getServerIp());
            response.put("port", result.getPort());
            response.put("status", result.getStatus());

            if (result.getError() != null) {
                response.put("error", result.getError());
            }

            if (result.getResponseTimeMs() > 0) {
                response.put("responseTimeMs", result.getResponseTimeMs());
            }

            logger.info("Health check result for {}:{} - Status: {}",
                    appServerIp, port, result.getStatus());
            if (result.getStatus().equals("ERROR")){
                return ResponseEntity.internalServerError().body(result.getError());
            }
            if (result.getStatus().equals("OFF")){
                return ResponseEntity.status(503).body("FAILED");
            }
            return ResponseEntity.ok("SUCCESS");

        } catch (Exception e) {
            logger.error("Error checking server on port {}: {}", port, e.getMessage(), e);
//            Map<String, Object> error = new HashMap<>();
//            error.put("error", "Health check failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}