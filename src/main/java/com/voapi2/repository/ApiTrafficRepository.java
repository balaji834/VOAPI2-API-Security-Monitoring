
package com.voapi2.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;

import com.voapi2.model.ApiTraffic;

public interface ApiTrafficRepository
        extends JpaRepository<ApiTraffic, Long> {

    long countByIpAddressAndTimestampAfter(
            String ipAddress,
            LocalDateTime timestamp
    );
}
