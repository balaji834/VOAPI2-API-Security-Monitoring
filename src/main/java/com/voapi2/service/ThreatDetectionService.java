
package com.voapi2.service;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

@Service
public class ThreatDetectionService {

    private final WekaThreatPredictionService wekaThreatPredictionService;

    public ThreatDetectionService(
            WekaThreatPredictionService wekaThreatPredictionService) {

        this.wekaThreatPredictionService =
                wekaThreatPredictionService;
    }

    /**
     * Existing rule-based threat detection.
     */
    public String detectThreat(String endpoint, String method) {

        if (endpoint == null || endpoint.isBlank()) {
            return "NORMAL";
        }

        String normalizedMethod = method == null
                ? ""
                : method.toUpperCase(Locale.ROOT);

        if (normalizedMethod.equals("TRACE")
                || normalizedMethod.equals("TRACK")) {
            return "SUSPICIOUS_HTTP_METHOD";
        }

        String path = endpoint.split("\\?", 2)[0];

        if (path.equals("/api/health")) {
            return "NORMAL";
        }

        String decodedEndpoint = normalizeEndpoint(endpoint);

        String lowerEndpoint =
                decodedEndpoint.toLowerCase(Locale.ROOT);

        // SQL Injection
        if (lowerEndpoint.contains("' or '")
                || lowerEndpoint.contains("' or 1=1")
                || lowerEndpoint.contains("\" or \"")
                || lowerEndpoint.contains(" or 1=1")
                || lowerEndpoint.contains("union select")
                || lowerEndpoint.contains("drop table")
                || lowerEndpoint.contains("select * from")
                || lowerEndpoint.contains("'='")
                || lowerEndpoint.contains("information_schema")
                || lowerEndpoint.contains("sleep(")
                || lowerEndpoint.contains("benchmark(")) {

            return "SQL Injection";
        }

        // Cross-Site Scripting
        if (lowerEndpoint.contains("<script")
                || lowerEndpoint.contains("javascript:")
                || lowerEndpoint.contains("onerror=")
                || lowerEndpoint.contains("onload=")
                || lowerEndpoint.contains("alert(")
                || lowerEndpoint.contains("document.cookie")
                || lowerEndpoint.contains("onmouseover=")) {

            return "Cross-Site Scripting (XSS)";
        }

        // Path Traversal
        if (lowerEndpoint.contains("../")
                || lowerEndpoint.contains("..\\")
                || lowerEndpoint.contains("%2e%2e")
                || lowerEndpoint.contains("..%2f")
                || lowerEndpoint.contains("%2e%2e%2f")
                || lowerEndpoint.contains("%5c..")) {

            return "Path Traversal";
        }

        return "NORMAL";
    }

    /**
     * Java Weka Random Forest prediction.
     * No Python HTTP service is required.
     */
    public String predictThreatWithMl(
            String method,
            String path,
            int statusCode,
            int requestsPerMinute,
            boolean hasIdParameter,
            boolean hasToken) {

        return wekaThreatPredictionService.predict(
                method,
                path,
                statusCode,
                requestsPerMinute,
                hasIdParameter,
                hasToken
        );
    }

    private String normalizeEndpoint(String endpoint) {

        if (endpoint == null || endpoint.isBlank()) {
            return "";
        }

        String result = endpoint;

        for (int i = 0; i < 3; i++) {

            try {
                String decoded = URLDecoder.decode(
                        result,
                        StandardCharsets.UTF_8
                );

                if (decoded.equals(result)) {
                    break;
                }

                result = decoded;

            } catch (IllegalArgumentException ex) {
                break;
            }
        }

        return result;
    }

    /**
     * Severity scores, not probabilities.
     */
    public int calculateRiskScore(String threatType) {

        if (threatType == null) {
            return 0;
        }

        switch (threatType) {

            case "BOLA":
                return 10;

            case "SQL Injection":
            case "SQL_INJECTION":
                return 9;

            case "JWT_MISUSE":
                return 9;

            case "EXCESSIVE_REQUEST_RATE":
                return 8;

            case "Cross-Site Scripting (XSS)":
            case "XSS":
                return 7;

            case "Path Traversal":
            case "PATH_TRAVERSAL":
                return 6;

            case "SUSPICIOUS_HTTP_METHOD":
                return 4;

            case "NORMAL":
            case "ML_UNAVAILABLE":
            default:
                return 0;
        }
    }

    /**
     * Preliminary BOLA risk analysis.
     */
    public String analyzeBolaRisk(
            Long authenticatedUserId,
            Long requestedUserId) {

        if (authenticatedUserId == null
                || requestedUserId == null) {

            return "UNKNOWN";
        }

        if (!authenticatedUserId.equals(requestedUserId)) {
            return "POTENTIAL_BOLA";
        }

        return "NORMAL";
    }

    /**
     * Combine risk scores, capped at 10.
     */
    public int calculateCombinedRiskScore(List<String> threatTypes) {

        if (threatTypes == null || threatTypes.isEmpty()) {
            return 0;
        }

        int totalScore = 0;

        for (String threatType : threatTypes) {

            if (threatType != null
                    && !"NORMAL".equals(threatType)
                    && !"ML_UNAVAILABLE".equals(threatType)) {

                totalScore += calculateRiskScore(threatType);
            }
        }

        return Math.min(totalScore, 10);
    }
}
