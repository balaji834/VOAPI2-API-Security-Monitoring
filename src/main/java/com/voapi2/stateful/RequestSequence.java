package com.voapi2.stateful;

import java.util.ArrayList;
import java.util.List;

public class RequestSequence {

    private List<StatefulRequest> requests = new ArrayList<>();

    public void addRequest(StatefulRequest request) {
        requests.add(request);
    }

    public List<StatefulRequest> getRequests() {
        return requests;
    }

    public void setRequests(List<StatefulRequest> requests) {
        this.requests = requests;
    }

    public int getSize() {
        return requests.size();
    }

    public void printSequence() {

        System.out.println("================================");
        System.out.println("STATEFUL REQUEST SEQUENCE");
        System.out.println("================================");

        for (int i = 0; i < requests.size(); i++) {

            StatefulRequest request = requests.get(i);

            System.out.println(
                    (i + 1) + ". "
                    + request.getMethod()
                    + " "
                    + request.getEndpoint()
            );

            System.out.println(
                    "   Purpose: "
                    + request.getDescription()
            );
        }

        System.out.println("================================");
    }
}