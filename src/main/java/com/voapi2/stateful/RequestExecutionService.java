
package com.voapi2.stateful;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class RequestExecutionService {

    private final RestTemplate restTemplate;
    private final StatefulExecutionService statefulExecutionService;
    private final ObjectMapper objectMapper;

    public RequestExecutionService(
            StatefulExecutionService statefulExecutionService,
            ObjectMapper objectMapper) {

        this.restTemplate = new RestTemplate();
        this.statefulExecutionService = statefulExecutionService;
        this.objectMapper = objectMapper;
    }

    public String executeGet(String endpoint) {

        try {

            String resolvedEndpoint =
                    statefulExecutionService.resolveEndpoint(endpoint);

            String url = "http://localhost:8080" + resolvedEndpoint;

            HttpEntity<String> request =
                    new HttpEntity<>(createHeaders());

            ResponseEntity<String> response =
                    restTemplate.exchange(
                            url,
                            HttpMethod.GET,
                            request,
                            String.class
                    );

            return response.getBody();

        } catch (Exception e) {

            return "GET request failed: " + e.getMessage();
        }
    }

    public String executePost(String endpoint, String requestBody) {

        try {

            String resolvedEndpoint =
                    statefulExecutionService.resolveEndpoint(endpoint);

            String url = "http://localhost:8080" + resolvedEndpoint;

            HttpHeaders headers = createHeaders();
            headers.set("Content-Type", "application/json");

            HttpEntity<String> request =
                    new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response =
                    restTemplate.exchange(
                            url,
                            HttpMethod.POST,
                            request,
                            String.class
                    );

            String responseBody = response.getBody();

            extractAndStoreState(responseBody);

            return responseBody;

        } catch (Exception e) {

            return "POST request failed: " + e.getMessage();
        }
    }

    public String executeDelete(String endpoint) {

        try {

            String resolvedEndpoint =
                    statefulExecutionService.resolveEndpoint(endpoint);

            String url = "http://localhost:8080" + resolvedEndpoint;

            HttpEntity<String> request =
                    new HttpEntity<>(createHeaders());

            ResponseEntity<String> response =
                    restTemplate.exchange(
                            url,
                            HttpMethod.DELETE,
                            request,
                            String.class
                    );

            return response.getBody();

        } catch (Exception e) {

            return "DELETE request failed: " + e.getMessage();
        }
    }

    private HttpHeaders createHeaders() {

        HttpHeaders headers = new HttpHeaders();

        String token = statefulExecutionService.getAuthToken();

        if (token != null && !token.isBlank()) {
            headers.setBearerAuth(token);
        }

        return headers;
    }

    private void extractAndStoreState(String responseBody) {

        if (responseBody == null || responseBody.isBlank()) {
            return;
        }

        try {

            JsonNode json = objectMapper.readTree(responseBody);

            if (json.hasNonNull("id")) {
                statefulExecutionService.storeUserId(
                        json.get("id").asText()
                );
            }

            if (json.hasNonNull("token")) {
                statefulExecutionService.storeAuthToken(
                        json.get("token").asText()
                );
            }

        } catch (Exception e) {

            System.out.println(
                    "Could not extract state from response: "
                            + e.getMessage()
            );
        }
    }

    public boolean hasAuthToken() {

        String token = statefulExecutionService.getAuthToken();

        return token != null && !token.isBlank();
    }

    public void clearExecutionState() {
        statefulExecutionService.clearState();
    }
}
