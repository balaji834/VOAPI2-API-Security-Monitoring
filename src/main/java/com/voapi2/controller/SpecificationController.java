package com.voapi2.controller;

import com.voapi2.model.ApiEndpoint;
import com.voapi2.service.SpecificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/specification")
public class SpecificationController {

    private final SpecificationService specificationService;

    public SpecificationController(
            SpecificationService specificationService) {

        this.specificationService =
                specificationService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<?> analyzeSpecification(
            @RequestBody String json) {

        try {

            List<ApiEndpoint> endpoints =
                    specificationService
                            .analyzeSpecification(json);

            Map<String, Object> response =
                    new HashMap<>();

            response.put("message",
                    "API specification analyzed successfully");

            response.put("totalEndpoints",
                    endpoints.size());

            response.put("endpoints",
                    endpoints);

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            Map<String, String> error =
                    new HashMap<>();

            error.put("error",
                    "Invalid OpenAPI specification");

            error.put("details",
                    e.getMessage());

            return ResponseEntity
                    .badRequest()
                    .body(error);
        }
    }
}