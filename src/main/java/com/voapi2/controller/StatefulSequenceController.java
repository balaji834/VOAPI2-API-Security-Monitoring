package com.voapi2.controller;

import com.voapi2.stateful.StatefulSequenceExecutor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stateful")
public class StatefulSequenceController {

    private final StatefulSequenceExecutor executor;

    public StatefulSequenceController(
            StatefulSequenceExecutor executor) {

        this.executor = executor;
    }

    @PostMapping("/execute-sequence/{projectId}")
    public List<String> executeSequence(
            @PathVariable Long projectId) {

        return executor.executeSequence(projectId);
    }
}