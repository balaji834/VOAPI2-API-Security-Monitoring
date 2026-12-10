package com.voapi2.stateful;

import java.util.HashMap;
import java.util.Map;

public class RequestState {

    private Map<String, String> variables =
            new HashMap<>();

    // Store a state variable
    public void setVariable(
            String name,
            String value) {

        variables.put(name, value);
    }

    // Get a state variable
    public String getVariable(
            String name) {

        return variables.get(name);
    }

    // Check whether a variable exists
    public boolean containsVariable(
            String name) {

        return variables.containsKey(name);
    }

    // Get all variables
    public Map<String, String> getVariables() {

        return variables;
    }

    // Clear all state
    public void clear() {

        variables.clear();
    }
}