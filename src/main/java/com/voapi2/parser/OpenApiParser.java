
package com.voapi2.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.voapi2.model.ApiEndpoint;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class OpenApiParser {

    private final ObjectMapper jsonMapper = new ObjectMapper();

    private final ObjectMapper yamlMapper =
            new ObjectMapper(new YAMLFactory());

    private static final int MAX_SPECIFICATION_LENGTH = 1_000_000;

    private static final Set<String> HTTP_METHODS =
            new HashSet<>(Arrays.asList(
                    "GET", "POST", "PUT", "PATCH",
                    "DELETE", "OPTIONS", "HEAD"
            ));

    public List<ApiEndpoint> parse(String specification)
            throws Exception {

        if (specification == null || specification.isBlank()) {
            throw new IllegalArgumentException(
                    "OpenAPI specification must not be empty");
        }

        if (specification.length() > MAX_SPECIFICATION_LENGTH) {
            throw new IllegalArgumentException(
                    "OpenAPI specification exceeds the maximum "
                    + "allowed size of 1,000,000 characters");
        }

        JsonNode root = parseDocument(specification);

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(
                    "Invalid OpenAPI document");
        }

        JsonNode paths = root.get("paths");

        if (paths == null || !paths.isObject()) {
            throw new IllegalArgumentException(
                    "OpenAPI specification does not contain valid paths");
        }

        List<ApiEndpoint> endpoints = new ArrayList<>();

        Iterator<Map.Entry<String, JsonNode>> pathIterator =
                paths.fields();

        while (pathIterator.hasNext()) {

            Map.Entry<String, JsonNode> pathEntry =
                    pathIterator.next();

            String path = pathEntry.getKey();
            JsonNode methods = pathEntry.getValue();

            if (!methods.isObject()) {
                continue;
            }

            Iterator<Map.Entry<String, JsonNode>> methodIterator =
                    methods.fields();

            while (methodIterator.hasNext()) {

                Map.Entry<String, JsonNode> methodEntry =
                        methodIterator.next();

                String method = methodEntry.getKey()
                        .toUpperCase(Locale.ROOT);

                if (!HTTP_METHODS.contains(method)) {
                    continue;
                }

                JsonNode operationNode = methodEntry.getValue();

                if (!operationNode.isObject()) {
                    continue;
                }

                String operation = "";

                if (operationNode.hasNonNull("summary")) {
                    operation =
                            operationNode.get("summary").asText();

                } else if (operationNode.hasNonNull("operationId")) {
                    operation =
                            operationNode.get("operationId").asText();
                }

                boolean securityCritical =
                        isSecurityCritical(path, method);

                ApiEndpoint endpoint = new ApiEndpoint(
                        path,
                        method,
                        operation,
                        securityCritical
                );

                endpoints.add(endpoint);
            }
        }

        if (endpoints.isEmpty()) {
            throw new IllegalArgumentException(
                    "No valid HTTP endpoints found in specification");
        }

        return endpoints;
    }

    private JsonNode parseDocument(String specification)
            throws Exception {

        String content = specification.trim();

        if (content.startsWith("{") || content.startsWith("[")) {
            return jsonMapper.readTree(content);
        }

        return yamlMapper.readTree(content);
    }

    private boolean isSecurityCritical(
            String path,
            String method) {

        if (path.matches(".*\\{[^/]+\\}.*")) {
            return true;
        }

        return method.equals("POST")
                || method.equals("PUT")
                || method.equals("PATCH")
                || method.equals("DELETE");
    }
}
