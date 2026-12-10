
package com.voapi2.controller;

import com.voapi2.stateful.RequestSequence;
import com.voapi2.stateful.StatefulRequestService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stateful")
public class StatefulRequestController {

    private final StatefulRequestService statefulRequestService;

    public StatefulRequestController(
            StatefulRequestService statefulRequestService) {
        this.statefulRequestService = statefulRequestService;
    }

    @GetMapping("/sequence/{projectId}")
    public RequestSequence generateSequence(
            @PathVariable Long projectId) {
        return statefulRequestService.generateSequence(projectId);
    }
}
