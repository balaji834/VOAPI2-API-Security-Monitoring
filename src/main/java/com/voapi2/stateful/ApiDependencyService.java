package com.voapi2.stateful;

import com.voapi2.model.ApiDefinition;
import com.voapi2.repository.ApiDefinitionRepository;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ApiDependencyService {

    private final ApiDefinitionRepository apiDefinitionRepository;

    public ApiDependencyService(
            ApiDefinitionRepository apiDefinitionRepository) {

        this.apiDefinitionRepository = apiDefinitionRepository;
    }

    public List<ApiDependency> findDependencies(Long projectId) {

        List<ApiDefinition> apiDefinitions =
                apiDefinitionRepository.findByProjectId(projectId);

        List<ApiDependency> dependencies =
                new ArrayList<>();

        for (ApiDefinition source : apiDefinitions) {

            for (ApiDefinition target : apiDefinitions) {

                if (source == target) {
                    continue;
                }

                String sourceEndpoint =
                        source.getEndpoint();

                String targetEndpoint =
                        target.getEndpoint();

                /*
                 * Example:
                 *
                 * POST /api/users
                 *        ↓
                 * GET /api/users/{id}
                 *
                 * The {id} parameter indicates
                 * a dependency on a user ID.
                 */

                if (targetEndpoint.contains("{id}")
                        && sourceEndpoint.equals("/api/users")) {

                    ApiDependency dependency =
                            new ApiDependency();

                    dependency.setSourceEndpoint(
                            sourceEndpoint);

                    dependency.setTargetEndpoint(
                            targetEndpoint);

                    dependency.setDependencyType(
                            "ID");

                    dependencies.add(dependency);
                }
            }
        }

        return dependencies;
    }
}