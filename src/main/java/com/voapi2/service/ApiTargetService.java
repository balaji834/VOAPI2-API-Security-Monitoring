
package com.voapi2.service;

import com.voapi2.model.ApiEndpoint;
import com.voapi2.model.ApiTarget;
import com.voapi2.parser.OpenApiParser;
import com.voapi2.repository.ApiTargetRepository;
import com.voapi2.security.ExternalTargetUrlValidator;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ApiTargetService {

    private final ApiTargetRepository repository;
    private final OpenApiParser parser;
    private final ExternalTargetUrlValidator urlValidator;

    public ApiTargetService(
            ApiTargetRepository repository,
            ExternalTargetUrlValidator urlValidator) {

        this.repository = repository;
        this.urlValidator = urlValidator;
        this.parser = new OpenApiParser();
    }

    public ApiTarget registerTarget(
            String targetName,
            String targetType,
            String baseUrl,
            String specification,
            Boolean authorizedToTest) throws Exception {

        if (targetName == null || targetName.isBlank()) {
            throw new IllegalArgumentException(
                    "Target name is required");
        }

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Base URL is required");
        }

        if (targetType == null
                || !(targetType.equalsIgnoreCase("LOCAL")
                || targetType.equalsIgnoreCase("EXTERNAL"))) {
            throw new IllegalArgumentException(
                    "Target type must be LOCAL or EXTERNAL");
        }

        String normalizedType =
                targetType.trim().toUpperCase(Locale.ROOT);

        String normalizedUrl = baseUrl.trim();

        if ("LOCAL".equals(normalizedType)) {

            if (!"http://localhost:8080"
                    .equalsIgnoreCase(normalizedUrl)) {
                throw new IllegalArgumentException(
                        "LOCAL target must use http://localhost:8080");
            }

        } else {

            if (!Boolean.TRUE.equals(authorizedToTest)) {
                throw new IllegalArgumentException(
                        "Authorization confirmation is required for external API testing");
            }

            urlValidator.validate(normalizedUrl);
        }

        List<ApiEndpoint> endpoints = parser.parse(specification);

        if (endpoints.isEmpty()) {
            throw new IllegalArgumentException(
                    "No API endpoints found");
        }

        ApiTarget target = new ApiTarget();

        target.setTargetName(targetName.trim());
        target.setTargetType(normalizedType);
        target.setBaseUrl(normalizedUrl);
        target.setSpecification(specification);

        target.setAuthorizedToTest(
                "EXTERNAL".equals(normalizedType)
                        && Boolean.TRUE.equals(authorizedToTest));

        return repository.save(target);
    }

    public List<ApiTarget> getAllTargets() {
        return repository.findAll();
    }

    public ApiTarget getTargetById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "API target not found: " + id));
    }
}
