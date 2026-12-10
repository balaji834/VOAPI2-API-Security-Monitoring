package com.voapi2.controller;

import com.voapi2.stateful.ApiDependency;
import com.voapi2.stateful.ApiDependencyService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stateful")
public class ApiDependencyController {

    private final ApiDependencyService apiDependencyService;

    public ApiDependencyController(
            ApiDependencyService apiDependencyService) {

        this.apiDependencyService = apiDependencyService;
    }

    @GetMapping("/dependencies/{projectId}")
    public List<ApiDependency> getDependencies(
            @PathVariable Long projectId) {

        return apiDependencyService.findDependencies(projectId);
    }
}