
package com.voapi2.testing;

import com.voapi2.model.ApiTraffic;
import com.voapi2.repository.ApiTrafficRepository;
import com.voapi2.security.ExternalTargetUrlValidator;
import com.voapi2.service.ThreatDetectionService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

@Component
public class ApiRequestExecutor {

    private static final Logger logger =
            LoggerFactory.getLogger(ApiRequestExecutor.class);

    private static final int MAX_RESPONSE_BYTES = 1_048_576;

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

    private final ExternalTargetUrlValidator urlValidator;
    private final ApiTrafficRepository apiTrafficRepository;
    private final ThreatDetectionService threatDetectionService;

    public ApiRequestExecutor(
            ExternalTargetUrlValidator urlValidator,
            ApiTrafficRepository apiTrafficRepository,
            ThreatDetectionService threatDetectionService) {

        this.urlValidator = urlValidator;
        this.apiTrafficRepository = apiTrafficRepository;
        this.threatDetectionService = threatDetectionService;
    }

    public static class ExecutionResponse {

        private final int statusCode;
        private final String responseBody;

        public ExecutionResponse(int statusCode, String responseBody) {
            this.statusCode = statusCode;
            this.responseBody = responseBody;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getResponseBody() {
            return responseBody;
        }
    }

    public int execute(
            String baseUrl,
            String endpoint,
            String method,
            String payload) throws Exception {

        return executeWithResponse(
                baseUrl, endpoint, method, payload, null)
                .getStatusCode();
    }

    public int execute(
            String baseUrl,
            String endpoint,
            String method,
            String payload,
            String bearerToken) throws Exception {

        return executeWithResponse(
                baseUrl, endpoint, method, payload, bearerToken)
                .getStatusCode();
    }

    public ExecutionResponse executeWithResponse(
            String baseUrl,
            String endpoint,
            String method,
            String payload,
            String bearerToken) throws Exception {

        return executeWithResponse(
                baseUrl, endpoint, method, payload,
                bearerToken, false, null, null);
    }

    public ExecutionResponse executeWithResponse(
            String baseUrl,
            String endpoint,
            String method,
            String payload,
            String bearerToken,
            boolean sendInvalidToken) throws Exception {

        return executeWithResponse(
                baseUrl, endpoint, method, payload,
                bearerToken, sendInvalidToken, null, null);
    }

    public ExecutionResponse executeWithResponse(
            String baseUrl,
            String endpoint,
            String method,
            String payload,
            String bearerToken,
            boolean sendInvalidToken,
            Long targetId,
            String targetType) throws Exception {

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Base URL is required");
        }

        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("Endpoint is required");
        }

        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException("HTTP method is required");
        }

        URI baseUri = URI.create(baseUrl.trim());
        validateBaseUrl(baseUri);

        String safeEndpoint = endpoint.trim();

        if (!safeEndpoint.startsWith("/")) {
            safeEndpoint = "/" + safeEndpoint;
        }

        if (safeEndpoint.contains("://")
                || safeEndpoint.contains("\\")
                || safeEndpoint.contains("..")
                || safeEndpoint.contains("?")
                || safeEndpoint.contains("#")
                || safeEndpoint.startsWith("//")) {

            throw new IllegalArgumentException(
                    "Unsafe API endpoint path");
        }

        safeEndpoint = safeEndpoint.replaceAll(
                "\\{[^/{}]+\\}", "2");

        String safeBaseUrl = baseUrl.trim();

        while (safeBaseUrl.endsWith("/")) {
            safeBaseUrl = safeBaseUrl.substring(
                    0, safeBaseUrl.length() - 1);
        }

        String finalUrl = safeBaseUrl + safeEndpoint;
        URI requestUri = URI.create(finalUrl);

        String normalizedMethod =
                method.trim().toUpperCase(Locale.ROOT);

        HttpRequest.Builder requestBuilder =
                HttpRequest.newBuilder()
                        .uri(requestUri)
                        .timeout(Duration.ofSeconds(20))
                        .header("Accept", "application/json");

        if (bearerToken != null && !bearerToken.isBlank()) {
            requestBuilder.header(
                    "Authorization", "Bearer " + bearerToken);
        }

        if (sendInvalidToken) {
            requestBuilder.header(
                    "Authorization", "Bearer invalid.voapi2.token");
        }

        switch (normalizedMethod) {
            case "GET":
            case "HEAD":
            case "DELETE":
            case "OPTIONS":
                requestBuilder.method(
                        normalizedMethod,
                        HttpRequest.BodyPublishers.noBody());
                break;

            case "POST":
            case "PUT":
            case "PATCH":
                requestBuilder.header(
                        "Content-Type", "application/json");
                requestBuilder.method(
                        normalizedMethod,
                        HttpRequest.BodyPublishers.ofString(
                                payload == null ? "" : payload));
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported HTTP method: " + normalizedMethod);
        }

        HttpRequest request = requestBuilder.build();

        logger.info(
                "VOAPI2+ outbound request: {} {}",
                normalizedMethod, finalUrl);

        long startTime = System.currentTimeMillis();

        HttpResponse<InputStream> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofInputStream());

        String responseBody;

        try (InputStream responseStream = response.body()) {

            responseBody = readLimitedResponseBody(responseStream);

        } catch (IOException e) {

            long responseTime =
                    System.currentTimeMillis() - startTime;

            recordOutboundTraffic(
                    safeEndpoint,
                    normalizedMethod,
                    response.statusCode(),
                    responseTime,
                    targetId,
                    targetType,
                    baseUrl,
                    bearerToken != null || sendInvalidToken);

            throw e;
        }

        long responseTime =
                System.currentTimeMillis() - startTime;

        logger.info(
                "VOAPI2+ outbound response status: {}",
                response.statusCode());

        recordOutboundTraffic(
                safeEndpoint,
                normalizedMethod,
                response.statusCode(),
                responseTime,
                targetId,
                targetType,
                baseUrl,
                bearerToken != null || sendInvalidToken);

        return new ExecutionResponse(
                response.statusCode(),
                responseBody);
    }

    private String readLimitedResponseBody(
            InputStream responseStream) throws IOException {

        byte[] responseBytes =
                responseStream.readNBytes(MAX_RESPONSE_BYTES + 1);

        if (responseBytes.length > MAX_RESPONSE_BYTES) {
            throw new IOException(
                    "External API response exceeded the maximum "
                    + "allowed size of 1 MB");
        }

        return new String(
                responseBytes,
                StandardCharsets.UTF_8);
    }

    private void recordOutboundTraffic(
            String endpoint,
            String method,
            int statusCode,
            long responseTime,
            Long targetId,
            String targetType,
            String baseUrl,
            boolean hasToken) {

        try {
            ApiTraffic traffic = new ApiTraffic();

            traffic.setEndpoint(endpoint);
            traffic.setIpAddress("VOAPI2_OUTBOUND");
            traffic.setMethod(method);
            traffic.setStatusCode(statusCode);
            traffic.setResponseTime(responseTime);

            traffic.setTrafficDirection("OUTBOUND");
            traffic.setTargetId(targetId);
            traffic.setTargetType(targetType);
            traffic.setTargetBaseUrl(baseUrl);

            // This identifies a test execution, not a confirmed attack.
            traffic.setThreatType("OUTBOUND_API_TEST");
            traffic.setRiskScore(0);

            String prediction =
                    threatDetectionService.predictThreatWithMl(
                            method,
                            endpoint,
                            statusCode,
                            0,
                            endpoint.matches(".*\\d+.*"),
                            hasToken);

            traffic.setMlPrediction(prediction);

            apiTrafficRepository.save(traffic);

        } catch (RuntimeException e) {
            logger.error(
                    "Failed to save outbound traffic record for {}",
                    endpoint, e);
        }
    }

    private void validateBaseUrl(URI baseUri) {

        String scheme = baseUri.getScheme();
        String host = baseUri.getHost();
        int port = baseUri.getPort();

        if (host == null
                || baseUri.getUserInfo() != null
                || baseUri.getQuery() != null
                || baseUri.getFragment() != null) {

            throw new IllegalArgumentException(
                    "Invalid API base URL");
        }

        boolean localHost =
                host.equalsIgnoreCase("localhost")
                || host.equals("127.0.0.1")
                || host.equals("::1");

        if (localHost) {

            if (!"http".equalsIgnoreCase(scheme)
                    || (port != -1 && port != 8080)
                    || (baseUri.getPath() != null
                    && !baseUri.getPath().isEmpty()
                    && !"/".equals(baseUri.getPath()))) {

                throw new IllegalArgumentException(
                        "Invalid local API URL");
            }

            return;
        }

        urlValidator.validate(baseUri.toString());
    }
}
