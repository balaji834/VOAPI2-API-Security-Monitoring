
package com.voapi2.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/validation-test")
public class ValidationTestController {

    @PostMapping
    public ResponseEntity<?> validateInput(
            @RequestBody(required = false) Map<String, Object> body) {

        if (body == null || body.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Validation failed",
                           "message", "Request body must not be empty"));
        }

        Object input = body.get("testInput");

        if (!(input instanceof String) || ((String) input).isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Validation failed",
                           "message", "testInput must be a non-empty string"));
        }

        String value = ((String) input).trim();

        if (value.length() > 20) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of("error", "Validation failed",
                                 "message", "testInput must be 20 characters or fewer"));
        }

        return ResponseEntity.ok(
                Map.of("message", "Input validation passed"));
    }
}
