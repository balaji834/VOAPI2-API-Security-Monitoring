package com.voapi2.controller;

import com.voapi2.model.ApiTraffic;
import com.voapi2.repository.ApiTrafficRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/traffic")
public class TrafficController {

    private final ApiTrafficRepository apiTrafficRepository;

    public TrafficController(ApiTrafficRepository apiTrafficRepository) {
        this.apiTrafficRepository = apiTrafficRepository;
    }

    @GetMapping
    public List<ApiTraffic> getAllTraffic() {
        return apiTrafficRepository.findAll();
    }
}