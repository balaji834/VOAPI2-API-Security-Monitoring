
package com.voapi2.controller;

import java.time.LocalDateTime;
import java.util.List;

import com.voapi2.model.User;
import com.voapi2.model.ApiTraffic;
import com.voapi2.monitoring.TrafficMonitoringFilter;
import com.voapi2.repository.UserRepository;
import com.voapi2.repository.ApiTrafficRepository;
import com.voapi2.service.ThreatDetectionService;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger logger =
            LoggerFactory.getLogger(UserController.class);

    private final UserRepository userRepository;
    private final ApiTrafficRepository apiTrafficRepository;
    private final ThreatDetectionService threatDetectionService;

    public UserController(
            UserRepository userRepository,
            ApiTrafficRepository apiTrafficRepository,
            ThreatDetectionService threatDetectionService) {

        this.userRepository = userRepository;
        this.apiTrafficRepository = apiTrafficRepository;
        this.threatDetectionService = threatDetectionService;
    }

    private Long getAuthenticatedUserId(String username) {

        if ("user1".equals(username)) {
            return 1L;
        }

        if ("user2".equals(username)) {
            return 2L;
        }

        return null;
    }

    private void recordBolaAttempt(
            HttpServletRequest request,
            int statusCode) {

        request.setAttribute(
                TrafficMonitoringFilter.BOLA_RECORDED_ATTRIBUTE,
                Boolean.TRUE);

        String endpoint = request.getRequestURI();
        String ipAddress = request.getRemoteAddr();
        String method = request.getMethod();

        String mlPrediction = "ML_UNAVAILABLE";

        try {

            LocalDateTime windowStart =
                    LocalDateTime.now().minusSeconds(60);

            long requestCount =
                    apiTrafficRepository.countByIpAddressAndTimestampAfter(
                            ipAddress, windowStart);

            int requestsPerMinute =
                    (int) Math.min(requestCount, Integer.MAX_VALUE);

            boolean hasIdParameter =
                    endpoint.matches(".*\\d+.*")
                    || endpoint.contains("{id}");

            String authorization =
                    request.getHeader("Authorization");

            boolean hasToken =
                    authorization != null
                    && authorization.regionMatches(
                            true, 0, "Bearer ", 0, 7);

            mlPrediction =
                    threatDetectionService.predictThreatWithMl(
                            method,
                            endpoint,
                            statusCode,
                            requestsPerMinute,
                            hasIdParameter,
                            hasToken);

        } catch (RuntimeException ex) {

            logger.warn(
                    "BOLA ML prediction failed for endpoint {}",
                    endpoint,
                    ex);
        }

        ApiTraffic traffic = new ApiTraffic();

        traffic.setEndpoint(endpoint);
        traffic.setIpAddress(ipAddress);
        traffic.setMethod(method);
        traffic.setStatusCode(statusCode);
        traffic.setResponseTime(0L);
        traffic.setThreatType("BOLA");

        traffic.setRiskScore(
                threatDetectionService.calculateRiskScore("BOLA"));

        traffic.setMlPrediction(mlPrediction);

        apiTrafficRepository.save(traffic);
    }

    private ResponseEntity<?> authenticationRequired(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authentication required");
        }

        return null;
    }

    @GetMapping
    public ResponseEntity<?> getAllUsers(
            Authentication authentication,
            HttpServletRequest request) {

        ResponseEntity<?> authError =
                authenticationRequired(authentication);

        if (authError != null) {
            return authError;
        }

        Long authenticatedUserId =
                getAuthenticatedUserId(authentication.getName());

        if (authenticatedUserId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Access denied");
        }

        return userRepository.findById(authenticatedUserId)
                .<ResponseEntity<?>>map(user ->
                        ResponseEntity.ok(List.of(user)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request) {

        ResponseEntity<?> authError =
                authenticationRequired(authentication);

        if (authError != null) {
            return authError;
        }

        Long authenticatedUserId =
                getAuthenticatedUserId(authentication.getName());

        if (authenticatedUserId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Access denied");
        }

        if (!authenticatedUserId.equals(id)) {

            recordBolaAttempt(
                    request, HttpStatus.FORBIDDEN.value());

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("BOLA detected: You cannot access another user's data");
        }

        return userRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createUser(
            @RequestBody User user,
            Authentication authentication) {

        ResponseEntity<?> authError =
                authenticationRequired(authentication);

        if (authError != null) {
            return authError;
        }

        Long authenticatedUserId =
                getAuthenticatedUserId(authentication.getName());

        if (authenticatedUserId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Access denied");
        }

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body("User creation is disabled for the current demo ownership model");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request) {

        ResponseEntity<?> authError =
                authenticationRequired(authentication);

        if (authError != null) {
            return authError;
        }

        Long authenticatedUserId =
                getAuthenticatedUserId(authentication.getName());

        if (authenticatedUserId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Access denied");
        }

        if (!authenticatedUserId.equals(id)) {

            recordBolaAttempt(
                    request, HttpStatus.FORBIDDEN.value());

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("BOLA detected: You cannot delete another user's data");
        }

        if (!userRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        userRepository.deleteById(id);

        return ResponseEntity.ok("User deleted successfully");
    }
}
