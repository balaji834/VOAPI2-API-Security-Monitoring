
package com.voapi2.stateful;

import java.util.ArrayList;
import java.util.List;

public class StatefulExecutionRequest {

    private List<StatefulRequest> requests = new ArrayList<>();

    public StatefulExecutionRequest() {
    }

    public List<StatefulRequest> getRequests() {
        return requests;
    }

    public void setRequests(List<StatefulRequest> requests) {
        this.requests = requests;
    }
}
