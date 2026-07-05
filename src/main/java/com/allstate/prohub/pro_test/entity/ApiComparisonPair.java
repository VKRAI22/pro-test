package com.allstate.prohub.pro_test.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Setter
@Getter
@Entity
@Table(name = "api_comparison_pairs")

public class ApiComparisonPair {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String applicationModule;
    private String sourceEnv;
    private String targetEnv;

    private int sourceStatusCode;
    private int targetStatusCode;

    private boolean isMatched;

    @Column(columnDefinition = "CLOB")
    private String diffMessage;

    @Lob @Column(columnDefinition = "CLOB")
    private String sourceRequestBody;

    @Lob @Column(columnDefinition = "CLOB")
    private String sourceResponseBody;

    @Lob @Column(columnDefinition = "CLOB")
    private String targetRequestBody;

    @Lob @Column(columnDefinition = "CLOB")
    private String targetResponseBody;

    private LocalDateTime executionTime = LocalDateTime.now();


    public ApiComparisonPair() {
    }

}