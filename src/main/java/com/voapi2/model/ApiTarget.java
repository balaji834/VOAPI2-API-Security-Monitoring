
package com.voapi2.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "api_targets")
public class ApiTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String targetName;

    @Column(nullable = false)
    private String targetType;

    @Column(nullable = false, length = 1000)
    private String baseUrl;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String specification;

    @Column(name = "authorized_to_test")
    private Boolean authorizedToTest = false;

    private LocalDateTime createdAt;

    public ApiTarget() {
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (authorizedToTest == null) {
            authorizedToTest = false;
        }
    }

    public Long getId() {
        return id;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getSpecification() {
        return specification;
    }

    public void setSpecification(String specification) {
        this.specification = specification;
    }

    public Boolean getAuthorizedToTest() {
        return authorizedToTest;
    }

    public void setAuthorizedToTest(Boolean authorizedToTest) {
        this.authorizedToTest = authorizedToTest;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
