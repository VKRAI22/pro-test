package com.allstate.prohub.pro_test.repository;

import com.allstate.prohub.pro_test.entity.ApiComparisonPair;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ApiComparisonRepository extends JpaRepository<ApiComparisonPair, Long> {
    // Standard JpaRepository gives us save(), findAll(), count(), etc. out-of-the-box
}