
package com.voapi2.stateful;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class StatefulSequenceExecutor {

    private final StatefulRequestService statefulRequestService;
    private final RequestExecutionService requestExecutionService;

    public StatefulSequenceExecutor(
            StatefulRequestService statefulRequestService,
            RequestExecutionService requestExecutionService) {

        this.statefulRequestService = statefulRequestService;
        this.requestExecutionService = requestExecutionService;
    }

    public List<String> executeSequence(Long projectId) {

        List<String> results = new ArrayList<>();

        // Remove state left by any previous execution on this thread.
        requestExecutionService.clearExecutionState();

        try {

            RequestSequence sequence =
                    statefulRequestService.generateSequence(projectId);

            // 1. Authenticate using JWT.
            String loginBody = """
                    {
                        "username": "user1",
                        "password": "Pass123!"
                    }
                    """;

            String loginResult =
                    requestExecutionService.executePost(
                            "/api/jwt/generate",
                            loginBody
                    );

            results.add(
                    "POST /api/jwt/generate -> " + loginResult
            );

            // Stop if JWT authentication failed.
            if (!requestExecutionService.hasAuthToken()) {

                results.add(
                        "SEQUENCE STOPPED: JWT authentication failed. "
                                + "No further requests were executed."
                );

                return results;
            }

            // 2. Execute generated API sequence.
            if (sequence == null || sequence.getRequests() == null) {

                results.add("SEQUENCE STOPPED: No requests were generated.");
                return results;
            }

            for (StatefulRequest request : sequence.getRequests()) {

                if (request == null) {
                    results.add("Skipped null request.");
                    continue;
                }

                String method = request.getMethod();
                String endpoint = request.getEndpoint();

                if (method == null || endpoint == null) {
                    results.add("Skipped request with missing method or endpoint.");
                    continue;
                }

                String result;

                if ("GET".equalsIgnoreCase(method)) {

                    result = requestExecutionService.executeGet(endpoint);

                } else if ("POST".equalsIgnoreCase(method)) {

                    String requestBody = """
                            {
                                "name": "Stateful User",
                                "email": "stateful@gmail.com"
                            }
                            """;

                    result = requestExecutionService.executePost(
                            endpoint,
                            requestBody
                    );

                } else if ("DELETE".equalsIgnoreCase(method)) {

                    result = requestExecutionService.executeDelete(endpoint);

                } else {

                    result = "Skipped unsupported method: " + method;
                }

                results.add(
                        method + " " + endpoint + " -> " + result
                );
            }

            return results;

        } finally {

            // Always remove token and user ID after execution.
            requestExecutionService.clearExecutionState();
        }
    }
}
