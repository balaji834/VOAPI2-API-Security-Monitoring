package com.voapi2.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.voapi2.model.ApiTraffic;
import com.voapi2.service.ApiTrafficService;

@RestController
@RequestMapping("/api/monitoring")
public class MonitoringController {

    private final ApiTrafficService apiTrafficService;

    public MonitoringController(ApiTrafficService apiTrafficService) {
        this.apiTrafficService = apiTrafficService;
    }

    @GetMapping("/traffic")
    public List<ApiTraffic> getTraffic() {
        return apiTrafficService.getAllTraffic();
    }
}