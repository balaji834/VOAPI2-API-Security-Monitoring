package com.voapi2.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.voapi2.model.ApiTraffic;
import com.voapi2.repository.ApiTrafficRepository;

@Service
public class ApiTrafficService {

    private final ApiTrafficRepository apiTrafficRepository;

    public ApiTrafficService(ApiTrafficRepository apiTrafficRepository) {
        this.apiTrafficRepository = apiTrafficRepository;
    }

    public ApiTraffic saveTraffic(ApiTraffic traffic) {
        return apiTrafficRepository.save(traffic);
    }

    public List<ApiTraffic> getAllTraffic() {
        return apiTrafficRepository.findAll();
    }
}