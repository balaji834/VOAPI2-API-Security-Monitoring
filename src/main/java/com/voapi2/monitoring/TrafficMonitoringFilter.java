
package com.voapi2.monitoring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voapi2.model.ApiTraffic;
import com.voapi2.repository.ApiTrafficRepository;
import com.voapi2.service.ThreatDetectionService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class TrafficMonitoringFilter extends OncePerRequestFilter {

    public static final String BOLA_RECORDED_ATTRIBUTE =
            "com.voapi2.bolaRecorded";

    public static final String JWT_MISUSE_RECORDED_ATTRIBUTE =
            "com.voapi2.jwtMisuseRecorded";

    private static final Logger logger =
            LoggerFactory.getLogger(TrafficMonitoringFilter.class);

    private static final int REQUEST_THRESHOLD = 10;
    private static final int TIME_WINDOW_SECONDS = 60;

    private final ApiTrafficRepository apiTrafficRepository;
    private final ThreatDetectionService threatDetectionService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TrafficMonitoringFilter(
            ApiTrafficRepository apiTrafficRepository,
            ThreatDetectionService threatDetectionService) {
        this.apiTrafficRepository = apiTrafficRepository;
        this.threatDetectionService = threatDetectionService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        return path != null
                && (path.equals("/dashboard")
                || path.startsWith("/dashboard/")
                || path.equals("/favicon.ico")
                || path.equals("/api/health"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        long startTime = System.currentTimeMillis();

        String endpoint = request.getRequestURI();
        String requestTarget = endpoint;

        if (request.getQueryString() != null) {
            requestTarget += "?" + request.getQueryString();
        }

        String method = request.getMethod();
        String ipAddress = request.getRemoteAddr();

        String detectedThreat =
                threatDetectionService.detectThreat(requestTarget, method);

        // Preserve existing rule-based blocking.
        if (isBlockableThreat(detectedThreat)) {
            blockAndRecord(
                    response, endpoint, ipAddress, method, detectedThreat);
            return;
        }

        // Preserve existing rate-limit logic.
        if (isEligibleForRateLimit(endpoint)
                && "NORMAL".equals(detectedThreat)) {

            LocalDateTime windowStart =
                    LocalDateTime.now().minusSeconds(TIME_WINDOW_SECONDS);

            long previousRequests =
                    apiTrafficRepository.countByIpAddressAndTimestampAfter(
                            ipAddress, windowStart);

            if (previousRequests >= REQUEST_THRESHOLD) {
                String threat = "EXCESSIVE_REQUEST_RATE";

                logger.warn(
                        "Blocked excessive request rate: ip={}, count={}",
                        ipAddress, previousRequests + 1);

                blockAndRecord(
                        response, endpoint, ipAddress, method, threat);
                return;
            }
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            long responseTime =
                    System.currentTimeMillis() - startTime;

            boolean bolaAlreadyRecorded = Boolean.TRUE.equals(
                    request.getAttribute(BOLA_RECORDED_ATTRIBUTE));

            boolean jwtMisuseAlreadyRecorded = Boolean.TRUE.equals(
                    request.getAttribute(JWT_MISUSE_RECORDED_ATTRIBUTE));

            if (bolaAlreadyRecorded || jwtMisuseAlreadyRecorded) {
                logger.info(
                        "Skipped duplicate security traffic record: {}",
                        endpoint);
            } else {
                int statusCode = response.getStatus();

                String confirmedThreat = detectedThreat;
                String mlPrediction = "ML_UNAVAILABLE";

                // Detect missing or invalid authentication credentials.
                if (statusCode == HttpServletResponse.SC_UNAUTHORIZED
                        && "NORMAL".equals(confirmedThreat)) {

                    confirmedThreat = "JWT_MISUSE";

                    logger.warn(
                            "JWT misuse detected: endpoint={}, method={}, status={}",
                            endpoint, method, statusCode);
                }

                try {
                    int requestsPerMinute = getRequestRate(ipAddress);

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

                    logger.info(
                            "ML prediction: endpoint={}, "
                                    + "confirmedThreat={}, mlPrediction={}",
                            endpoint, confirmedThreat, mlPrediction);

                    if (!"NORMAL".equals(mlPrediction)
                            && !"ML_UNAVAILABLE".equals(mlPrediction)) {
                        logger.warn(
                                "ML threat prediction: "
                                        + "endpoint={}, prediction={}",
                                endpoint, mlPrediction);
                    }

                } catch (RuntimeException ex) {
                    logger.warn(
                            "ML prediction failed for endpoint {}",
                            endpoint, ex);
                }

                recordTraffic(
                        endpoint,
                        ipAddress,
                        method,
                        statusCode,
                        responseTime,
                        confirmedThreat,
                        mlPrediction);
            }
        }
    }

    private int getRequestRate(String ipAddress) {
        LocalDateTime windowStart =
                LocalDateTime.now().minusSeconds(TIME_WINDOW_SECONDS);

        long count =
                apiTrafficRepository.countByIpAddressAndTimestampAfter(
                        ipAddress, windowStart);

        return (int) Math.min(count, Integer.MAX_VALUE);
    }

    private boolean isEligibleForRateLimit(String endpoint) {
        return endpoint != null
                && !endpoint.equals("/api/health")
                && !endpoint.equals("/api/monitoring/traffic")
                && !endpoint.startsWith("/dashboard/")
                && !endpoint.equals("/dashboard")
                && !endpoint.equals("/favicon.ico");
    }

    private boolean isBlockableThreat(String threat) {
        return "SQL Injection".equals(threat)
                || "Cross-Site Scripting (XSS)".equals(threat)
                || "Path Traversal".equals(threat)
                || "SUSPICIOUS_HTTP_METHOD".equals(threat);
    }

    private void blockAndRecord(
            HttpServletResponse response,
            String endpoint,
            String ipAddress,
            String method,
            String threat) throws IOException {

        recordTraffic(
                endpoint,
                ipAddress,
                method,
                HttpServletResponse.SC_FORBIDDEN,
                0L,
                threat,
                null);

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String safeThreat = objectMapper.writeValueAsString(threat);

        response.getWriter().write(
                "{\"error\":\"Suspicious request blocked\","
                        + "\"threatType\":" + safeThreat + "}");
    }

    private void recordTraffic(
            String endpoint,
            String ipAddress,
            String method,
            int statusCode,
            long responseTime,
            String threat,
            String mlPrediction) {

        try {
            ApiTraffic traffic = new ApiTraffic();
            traffic.setEndpoint(endpoint);
            traffic.setIpAddress(ipAddress);
            traffic.setMethod(method);
            traffic.setStatusCode(statusCode);
            traffic.setResponseTime(responseTime);
            traffic.setThreatType(threat);
            traffic.setRiskScore(
                    threatDetectionService.calculateRiskScore(threat));
            traffic.setMlPrediction(mlPrediction);

            apiTrafficRepository.save(traffic);

        } catch (RuntimeException e) {
            logger.error("Failed to save traffic record: {}", endpoint, e);
        }
    }
}
