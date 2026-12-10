
package com.voapi2.controller;

import com.voapi2.model.ApiTarget;
import com.voapi2.model.ApiEndpoint;
import com.voapi2.service.ApiTargetService;
import com.voapi2.parser.OpenApiParser;
import com.voapi2.testing.StatefulRequestGenerator;
import com.voapi2.testing.StatefulRequestGenerator.RequestStep;
import com.voapi2.testing.StatefulRequestGenerator.StepResult;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stateful")
public class StatefulExecutionController {

    private final StatefulRequestGenerator requestGenerator;
    private final ApiTargetService apiTargetService;
    private final OpenApiParser parser;

    public StatefulExecutionController(
            StatefulRequestGenerator requestGenerator,
            ApiTargetService apiTargetService,
            OpenApiParser parser) {

        this.requestGenerator = requestGenerator;
        this.apiTargetService = apiTargetService;
        this.parser = parser;
    }

    @PostMapping("/execute")
    public ResponseEntity<?> executeStatefulSequence(
            @RequestParam(defaultValue = "1") Long targetId,
            @RequestHeader(value = "Authorization", required = false)
            String authorizationHeader) {

        try {

            ApiTarget target =
                    apiTargetService.getTargetById(targetId);

            if ("EXTERNAL".equalsIgnoreCase(target.getTargetType())
                    && !Boolean.TRUE.equals(target.getAuthorizedToTest())) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(
                                "error",
                                "Authorization is required before testing an external API"));
            }

            String token = null;

            if ("LOCAL".equalsIgnoreCase(target.getTargetType())
                    && authorizationHeader != null
                    && authorizationHeader.startsWith("Bearer ")) {

                token = authorizationHeader.substring(7);
            }

            List<ApiEndpoint> endpoints =
                    parser.parse(target.getSpecification());

            ApiEndpoint collectionEndpoint = null;
            ApiEndpoint detailEndpoint = null;

            for (ApiEndpoint endpoint : endpoints) {

                if (!"GET".equalsIgnoreCase(endpoint.getMethod())) {
                    continue;
                }

                String path = endpoint.getPath();

                if (path == null) {
                    continue;
                }

                if (!path.contains("{")
                        && collectionEndpoint == null) {
                    collectionEndpoint = endpoint;
                }

                if (path.contains("{")
                        && detailEndpoint == null) {
                    detailEndpoint = endpoint;
                }
            }

            if (collectionEndpoint == null || detailEndpoint == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "error",
                                "The API specification must contain a GET collection endpoint and a GET detail endpoint"));
            }

            List<RequestStep> steps = new ArrayList<>();

            steps.add(new RequestStep(
                    collectionEndpoint.getPath(),
                    "GET",
                    null));

            steps.add(new RequestStep(
                    detailEndpoint.getPath(),
                    "GET",
                    null));

            List<StepResult> results =
                    requestGenerator.executeSequence(
                            target.getBaseUrl(),
                            steps,
                            token,
                            target.getId(),
                            target.getTargetType());

            return ResponseEntity.ok(
                    Map.of(
                            "targetId", target.getId(),
                            "targetName", target.getTargetName(),
                            "targetType", target.getTargetType(),
                            "sequenceSize", steps.size(),
                            "results", results));

        } catch (Exception e) {

            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "error", "Stateful execution failed",
                            "message", e.getMessage() == null
                                    ? "Unknown error"
                                    : e.getMessage()));
        }
    }
}
