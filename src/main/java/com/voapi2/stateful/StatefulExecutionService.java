
package com.voapi2.stateful;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class StatefulExecutionService {

    private final ThreadLocal<String> userId = new ThreadLocal<>();
    private final ThreadLocal<String> authToken = new ThreadLocal<>();

    public List<String> validateSequence(
            StatefulExecutionRequest executionRequest) {

        List<String> results = new ArrayList<>();

        if (executionRequest == null
                || executionRequest.getRequests() == null
                || executionRequest.getRequests().isEmpty()) {

            results.add("ERROR: No requests provided.");
            return results;
        }

        for (StatefulRequest request : executionRequest.getRequests()) {

            if (request == null) {
                results.add("ERROR: Request cannot be null.");
                continue;
            }

            if (request.getMethod() == null
                    || request.getEndpoint() == null) {

                results.add("ERROR: Each request needs method and endpoint.");
                continue;
            }

            String method = request.getMethod().trim().toUpperCase();
            String endpoint = request.getEndpoint().trim();

            if (!method.equals("GET")) {
                results.add("SKIPPED: Only GET requests are allowed: "
                        + method + " " + endpoint);
                continue;
            }

            if (!endpoint.equals("/users")
                    && !endpoint.equals("/users/1")
                    && !endpoint.equals("/api/users")
                    && !endpoint.equals("/api/users/1")) {

                results.add("REJECTED: Endpoint is not allowed: " + endpoint);
                continue;
            }

            results.add("VALIDATED: " + method + " " + endpoint);
        }

        return results;
    }

    public String resolveEndpoint(String endpoint) {

        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("Endpoint cannot be empty.");
        }

        if (endpoint.contains("{id}")) {

            String storedId = userId.get();

            if (storedId == null || storedId.isBlank()) {
                throw new IllegalStateException(
                        "No user ID is available for endpoint resolution."
                );
            }

            return endpoint.replace("{id}", storedId);
        }

        return endpoint;
    }

    public void storeUserId(String id) {

        if (id != null && !id.isBlank()) {
            userId.set(id);
        }
    }

    public void storeAuthToken(String token) {

        if (token != null && !token.isBlank()) {
            authToken.set(token);
        }
    }

    public String getAuthToken() {
        return authToken.get();
    }

    public void clearState() {
        userId.remove();
        authToken.remove();
    }
}
