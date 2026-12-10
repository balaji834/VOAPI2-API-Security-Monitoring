package com.voapi2.stateful;

public class ApiDependency {

    private String sourceEndpoint;
    private String targetEndpoint;
    private String dependencyType;

    public ApiDependency() {
    }

    public ApiDependency(
            String sourceEndpoint,
            String targetEndpoint,
            String dependencyType) {

        this.sourceEndpoint = sourceEndpoint;
        this.targetEndpoint = targetEndpoint;
        this.dependencyType = dependencyType;
    }

    public String getSourceEndpoint() {
        return sourceEndpoint;
    }

    public void setSourceEndpoint(String sourceEndpoint) {
        this.sourceEndpoint = sourceEndpoint;
    }

    public String getTargetEndpoint() {
        return targetEndpoint;
    }

    public void setTargetEndpoint(String targetEndpoint) {
        this.targetEndpoint = targetEndpoint;
    }

    public String getDependencyType() {
        return dependencyType;
    }

    public void setDependencyType(String dependencyType) {
        this.dependencyType = dependencyType;
    }

    @Override
    public String toString() {
        return sourceEndpoint
                + " -> "
                + targetEndpoint
                + " ("
                + dependencyType
                + ")";
    }
}