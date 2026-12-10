package com.voapi2.stateful;

public class StatefulRequest {

    private String method;
    private String endpoint;
    private String description;

    private String dependsOn;
    private String stateVariable;

    public StatefulRequest() {
    }

    public StatefulRequest(
            String method,
            String endpoint,
            String description) {

        this.method = method;
        this.endpoint = endpoint;
        this.description = description;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDependsOn() {
        return dependsOn;
    }

    public void setDependsOn(String dependsOn) {
        this.dependsOn = dependsOn;
    }

    public String getStateVariable() {
        return stateVariable;
    }

    public void setStateVariable(String stateVariable) {
        this.stateVariable = stateVariable;
    }

    @Override
    public String toString() {
        return method + " "
                + endpoint
                + " - "
                + description;
    }
}