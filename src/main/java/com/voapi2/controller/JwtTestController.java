
package com.voapi2.controller;

import com.voapi2.model.ApiTraffic;
import com.voapi2.monitoring.TrafficMonitoringFilter;
import com.voapi2.repository.ApiTrafficRepository;
import com.voapi2.security.JwtService;
import com.voapi2.service.ThreatDetectionService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/jwt")
public class JwtTestController {

    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ApiTrafficRepository apiTrafficRepository;
    private final ThreatDetectionService threatDetectionService;

    public JwtTestController(
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            ApiTrafficRepository apiTrafficRepository,
            ThreatDetectionService threatDetectionService) {

        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.apiTrafficRepository = apiTrafficRepository;
        this.threatDetectionService = threatDetectionService;
    }

    @PostMapping("/generate")
    public ResponseEntity<?> generateToken(
            @RequestBody Map<String, String> credentials) {

        String username = credentials.get("username");
        String password = credentials.get("password");

        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Username and password are required"));
        }

        try {
            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    username, password));

            String authenticatedUsername = authentication.getName();
            String token =
                    jwtService.generateToken(authenticatedUsername);

            return ResponseEntity.ok(
                    Map.of(
                            "username", authenticatedUsername,
                            "token", token));

        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error",
                            "Invalid username or password"));
        }
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(
            @RequestHeader(
                    value = "Authorization",
                    required = false) String authorizationHeader,
            HttpServletRequest request) {

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")
                || authorizationHeader.substring(7).isBlank()) {

            recordJwtMisuse(request);

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "valid", false,
                            "error", "A Bearer token is required"));
        }

        String token = authorizationHeader.substring(7).trim();

        try {
            Claims claims = jwtService.validateToken(token);

            return ResponseEntity.ok(
                    Map.of(
                            "valid", true,
                            "username", claims.getSubject(),
                            "expiresAt",
                            claims.getExpiration().toInstant().toString()));

        } catch (JwtException | IllegalArgumentException ex) {

            recordJwtMisuse(request);

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "valid", false,
                            "error", "Invalid or expired JWT"));
        }
    }

    private void recordJwtMisuse(HttpServletRequest request) {

        ApiTraffic traffic = new ApiTraffic();

        traffic.setEndpoint(request.getRequestURI());
        traffic.setIpAddress(request.getRemoteAddr());
        traffic.setMethod(request.getMethod());
        traffic.setStatusCode(HttpStatus.UNAUTHORIZED.value());
        traffic.setResponseTime(0L);
        traffic.setThreatType("JWT_MISUSE");
        traffic.setRiskScore(
                threatDetectionService.calculateRiskScore("JWT_MISUSE"));

        apiTrafficRepository.save(traffic);

        // Tell the monitoring filter that this request was already recorded.
        request.setAttribute(
                TrafficMonitoringFilter.JWT_MISUSE_RECORDED_ATTRIBUTE,
                Boolean.TRUE);
    }
}
