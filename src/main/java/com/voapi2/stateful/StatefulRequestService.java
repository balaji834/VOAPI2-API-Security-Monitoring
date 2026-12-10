
package com.voapi2.stateful;

import com.voapi2.model.ApiDefinition;
import com.voapi2.repository.ApiDefinitionRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class StatefulRequestService {

    private final ApiDefinitionRepository apiDefinitionRepository;

    public StatefulRequestService(
            ApiDefinitionRepository apiDefinitionRepository) {
        this.apiDefinitionRepository = apiDefinitionRepository;
    }

    public RequestSequence generateSequence(Long projectId) {

        List<ApiDefinition> apiDefinitions =
                apiDefinitionRepository.findByProjectId(projectId);

        RequestSequence sequence = new RequestSequence();

        boolean usersGetAdded = false;

        for (ApiDefinition api : apiDefinitions) {

            String method = api.getMethod();
            String endpoint = api.getEndpoint();

            if (method == null || endpoint == null) {
                continue;
            }

            method = method.trim().toUpperCase(Locale.ROOT);
            endpoint = endpoint.trim();

            // Accept either /users or /api/users.
            boolean usersCollection =
                    endpoint.equals("/users")
                    || endpoint.equals("/api/users");

            if (method.equals("GET") && usersCollection) {

                if (!usersGetAdded) {
                    StatefulRequest request = new StatefulRequest(
                            "GET",
                            endpoint,
                            "Retrieve users before requesting an individual user");

                    sequence.addRequest(request);
                    usersGetAdded = true;
                }

                continue;
            }

            // Keep the demo read-only: do not create or delete users.
            if (method.equals("POST")
                    && usersCollection) {
                continue;
            }

            if (method.equals("DELETE")
                    && (endpoint.startsWith("/users/")
                    || endpoint.startsWith("/api/users/"))) {
                continue;
            }

            // Recognize either individual-user path format.
            boolean individualUser =
                    endpoint.equals("/users/{id}")
                    || endpoint.equals("/api/users/{id}");

            if (method.equals("GET") && individualUser) {

                StatefulRequest request = new StatefulRequest(
                        "GET",
                        endpoint.replace("{id}", "1"),
                        "Retrieve demo user ID 1 after listing users");

                request.setDependsOn("GET " + 
                        (endpoint.startsWith("/api/")
                                ? "/api/users" : "/users"));

                request.setStateVariable("userId");

                sequence.addRequest(request);
                continue;
            }

            // Preserve other definitions without executing them.
            StatefulRequest request = new StatefulRequest(
                    method,
                    endpoint,
                    "Generated from API definition");

            sequence.addRequest(request);
        }

        return sequence;
    }
}
