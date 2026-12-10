package com.voapi2.model;

public class ApiEndpoint {

    private String path;
    private String method;
    private String operation;
    private boolean securityCritical;

    public ApiEndpoint() {
    }

    public ApiEndpoint(String path, String method, String operation, boolean securityCritical) {
        this.path = path;
        this.method = method;
        this.operation = operation;
        this.securityCritical = securityCritical;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public boolean isSecurityCritical() {
        return securityCritical;
    }

    public void setSecurityCritical(boolean securityCritical) {
        this.securityCritical = securityCritical;
    }
}