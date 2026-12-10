package com.voapi2.repository;

import com.voapi2.model.ApiDefinition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApiDefinitionRepository
        extends JpaRepository<ApiDefinition, Long> {

    List<ApiDefinition> findByProjectId(Long projectId);
}