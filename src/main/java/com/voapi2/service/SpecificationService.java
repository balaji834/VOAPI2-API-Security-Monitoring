package com.voapi2.service;

import com.voapi2.model.ApiEndpoint;
import com.voapi2.parser.OpenApiParser;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SpecificationService {

    private final OpenApiParser openApiParser =
            new OpenApiParser();

    public List<ApiEndpoint> analyzeSpecification(String json)
            throws Exception {

        return openApiParser.parse(json);
    }
}