
package com.voapi2.controller;

import com.voapi2.model.ApiTarget;
import com.voapi2.service.ApiTargetService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/targets")
public class ApiTargetController {

    private final ApiTargetService service;

    public ApiTargetController(ApiTargetService service) {
        this.service = service;
    }

    public static class TargetRequest {

        private String targetName;
        private String targetType;
        private String baseUrl;
        private String specification;
        private Boolean authorizedToTest;

        public String getTargetName() {
            return targetName;
        }

        public void setTargetName(String targetName) {
            this.targetName = targetName;
        }

        public String getTargetType() {
            return targetType;
        }

        public void setTargetType(String targetType) {
            this.targetType = targetType;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getSpecification() {
            return specification;
        }

        public void setSpecification(String specification) {
            this.specification = specification;
        }

        public Boolean getAuthorizedToTest() {
            return authorizedToTest;
        }

        public void setAuthorizedToTest(Boolean authorizedToTest) {
            this.authorizedToTest = authorizedToTest;
        }
    }

    @PostMapping
    public ResponseEntity<?> registerTarget(
            @RequestBody TargetRequest request) {

        try {

            ApiTarget target = service.registerTarget(
                    request.getTargetName(),
                    request.getTargetType(),
                    request.getBaseUrl(),
                    request.getSpecification(),
                    request.getAuthorizedToTest()
            );

            Map<String, Object> response =
                    new LinkedHashMap<>();

            response.put(
                    "message",
                    "API target registered successfully");

            response.put("id", target.getId());
            response.put("targetName", target.getTargetName());
            response.put("targetType", target.getTargetType());
            response.put("baseUrl", target.getBaseUrl());

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            Map<String, String> error =
                    new LinkedHashMap<>();

            error.put(
                    "error",
                    "API target registration failed");

            error.put("details", e.getMessage());

            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping
    public List<Map<String, Object>> getAllTargets() {

        return service.getAllTargets()
                .stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTargetById(
            @PathVariable Long id) {

        try {
            return ResponseEntity.ok(
                    toSummary(service.getTargetById(id)));

        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    private Map<String, Object> toSummary(ApiTarget target) {

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("id", target.getId());
        result.put("targetName", target.getTargetName());
        result.put("targetType", target.getTargetType());
        result.put("baseUrl", target.getBaseUrl());
        result.put("createdAt", target.getCreatedAt());

        return result;
    }
}
