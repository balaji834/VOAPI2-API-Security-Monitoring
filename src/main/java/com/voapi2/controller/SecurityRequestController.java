package com.voapi2.controller;

import com.voapi2.model.ApiDefinition;
import com.voapi2.repository.ApiDefinitionRepository;
import com.voapi2.stateful.RequestSequence;
import com.voapi2.stateful.SecurityRequestGenerator;
import com.voapi2.stateful.StatefulRequest;
import com.voapi2.stateful.StatefulRequestService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stateful")
public class SecurityRequestController {

    private final StatefulRequestService statefulRequestService;

    private final SecurityRequestGenerator securityRequestGenerator;

    public SecurityRequestController(
            StatefulRequestService statefulRequestService,
            SecurityRequestGenerator securityRequestGenerator) {

        this.statefulRequestService =
                statefulRequestService;

        this.securityRequestGenerator =
                securityRequestGenerator;
    }

    @GetMapping("/security-requests/{projectId}")
    public List<StatefulRequest> generateSecurityRequests(
            @PathVariable Long projectId) {

        RequestSequence sequence =
                statefulRequestService
                        .generateSequence(projectId);

        return securityRequestGenerator
                .generateSecurityRequests(sequence);
    }
}