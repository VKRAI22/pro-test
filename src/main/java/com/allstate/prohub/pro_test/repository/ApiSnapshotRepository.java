package com.allstate.prohub.pro_test.repository;


import com.allstate.prohub.pro_test.entity.ApiSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiSnapshotRepository extends JpaRepository<ApiSnapshot, Long> {
    // Finds the latest run for a specific application in an environment to match against
    Optional<ApiSnapshot> findFirstByEnvironmentAndApplicationNameAndRunTypeOrderByIdDesc(
            String environment, String applicationName, String runType);
}