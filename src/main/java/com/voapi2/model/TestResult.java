package com.voapi2.model;

public class TestResult {

    private String endpoint;
    private String method;
    private String vulnerabilityType;
    private String payload;
    private int statusCode;
    private String result;
    private String message;

    public TestResult() {
    }

    public TestResult(
            String endpoint,
            String method,
            String vulnerabilityType,
            String payload,
            int statusCode,
            String result,
            String message) {

        this.endpoint = endpoint;
        this.method = method;
        this.vulnerabilityType = vulnerabilityType;
        this.payload = payload;
        this.statusCode = statusCode;
        this.result = result;
        this.message = message;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getVulnerabilityType() {
        return vulnerabilityType;
    }

    public void setVulnerabilityType(String vulnerabilityType) {
        this.vulnerabilityType = vulnerabilityType;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}