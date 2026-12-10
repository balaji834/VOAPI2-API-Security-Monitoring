package com.voapi2.stateful;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SecurityRequestGenerator {

    public List<StatefulRequest> generateSecurityRequests(
            RequestSequence sequence) {

        List<StatefulRequest> securityRequests =
                new ArrayList<>();

        for (StatefulRequest request :
                sequence.getRequests()) {

            String endpoint =
                    request.getEndpoint();

            String method =
                    request.getMethod();

            // =====================================
            // ID / BOLA TEST
            // =====================================

            if (endpoint.contains("{id}")) {

                StatefulRequest bolaRequest =
                        new StatefulRequest();

                bolaRequest.setMethod(method);

                bolaRequest.setEndpoint(
                        endpoint.replace(
                                "{id}",
                                "999999"
                        )
                );

                bolaRequest.setDescription(
                        "BOLA/IDOR security test using another object ID"
                );

                bolaRequest.setDependsOn(
                        request.getDependsOn()
                );

                bolaRequest.setStateVariable(
                        request.getStateVariable()
                );

                securityRequests.add(
                        bolaRequest
                );
            }

            // =====================================
            // SQL INJECTION TEST
            // =====================================

            if (endpoint.contains("{id}")) {

                StatefulRequest sqlRequest =
                        new StatefulRequest();

                sqlRequest.setMethod(method);

                sqlRequest.setEndpoint(
                        endpoint.replace(
                                "{id}",
                                "' OR '1'='1"
                        )
                );

                sqlRequest.setDescription(
                        "SQL Injection security test"
                );

                securityRequests.add(
                        sqlRequest
                );
            }

            // =====================================
            // XSS TEST
            // =====================================

            if ("GET".equalsIgnoreCase(method)
                    && endpoint.contains("{id}")) {

                StatefulRequest xssRequest =
                        new StatefulRequest();

                xssRequest.setMethod(method);

                xssRequest.setEndpoint(
                        endpoint.replace(
                                "{id}",
                                "<script>alert(1)</script>"
                        )
                );

                xssRequest.setDescription(
                        "XSS security test"
                );

                securityRequests.add(
                        xssRequest
                );
            }
        }

        return securityRequests;
    }
}