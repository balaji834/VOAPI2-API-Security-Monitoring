
package com.voapi2.testing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class StatefulRequestGenerator {

    private final ApiRequestExecutor executor;

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    public StatefulRequestGenerator(
            ApiRequestExecutor executor) {
        this.executor = executor;
    }

    public static class RequestStep {

        private final String endpoint;
        private final String method;
        private final String payload;

        public RequestStep(
                String endpoint,
                String method,
                String payload) {
            this.endpoint = endpoint;
            this.method = method;
            this.payload = payload;
        }

        public String getEndpoint() {
            return endpoint;
        }

        public String getMethod() {
            return method;
        }

        public String getPayload() {
            return payload;
        }
    }

    public static class StepResult {

        private final String endpoint;
        private final String method;
        private final int statusCode;
        private final String responseBody;

        public StepResult(
                String endpoint,
                String method,
                int statusCode,
                String responseBody) {
            this.endpoint = endpoint;
            this.method = method;
            this.statusCode = statusCode;
            this.responseBody = responseBody;
        }

        public String getEndpoint() {
            return endpoint;
        }

        public String getMethod() {
            return method;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getResponseBody() {
            return responseBody;
        }
    }

    public List<StepResult> executeSequence(
            String baseUrl,
            List<RequestStep> steps,
            String bearerToken,
            Long targetId,
            String targetType) throws Exception {

        if (steps == null || steps.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one request step is required");
        }

        List<StepResult> results = new ArrayList<>();
        String resourceId = null;

        for (RequestStep step : steps) {

            if (step == null) {
                continue;
            }

            String endpoint = step.getEndpoint();

            if (endpoint.contains("{id}")) {

                if (resourceId == null) {
                    throw new IllegalStateException(
                            "Cannot resolve {id}: no resource ID "
                            + "was extracted from an earlier response.");
                }

                endpoint = endpoint.replace("{id}", resourceId);
            }

            ApiRequestExecutor.ExecutionResponse response =
                    executor.executeWithResponse(
                            baseUrl,
                            endpoint,
                            step.getMethod(),
                            step.getPayload(),
                            bearerToken,
                            false,
                            targetId,
                            targetType);

            results.add(new StepResult(
                    endpoint,
                    step.getMethod(),
                    response.getStatusCode(),
                    response.getResponseBody()));

            if ("GET".equalsIgnoreCase(step.getMethod())
                    && response.getStatusCode() >= 200
                    && response.getStatusCode() < 300) {

                resourceId = extractResourceId(
                        response.getResponseBody());
            }
        }

        return results;
    }

    private String extractResourceId(
            String responseBody) throws Exception {

        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }

        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode resourceNode = null;

        if (root.isArray() && !root.isEmpty()) {
            resourceNode = root.get(0);
        } else if (root.isObject()
                && root.hasNonNull("id")) {
            resourceNode = root;
        }

        if (resourceNode != null
                && resourceNode.hasNonNull("id")) {
            return resourceNode.get("id").asText();
        }

        return null;
    }
}
