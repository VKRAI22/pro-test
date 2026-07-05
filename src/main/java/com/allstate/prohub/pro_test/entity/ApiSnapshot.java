package com.allstate.prohub.pro_test.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "api_snapshots")
public class ApiSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String environment;
    private String applicationName;
    private String runType; // "PRERUN" or "POSTRUN"
    private int statusCode;
    private LocalDateTime executionTime;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String responseBody;

    // Constructors
    public ApiSnapshot() {}

    public ApiSnapshot(String environment, String applicationName, String runType, int statusCode, String responseBody) {
        this.environment = environment;
        this.applicationName = applicationName;
        this.runType = runType;
        this.statusCode = statusCode;
        this.executionTime = LocalDateTime.now();
        this.responseBody = responseBody;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getEnvironment() { return environment; }
    public String getApplicationName() { return applicationName; }
    public String getRunType() { return runType; }
    public int getStatusCode() { return statusCode; }
    public LocalDateTime getExecutionTime() { return executionTime; }
    public String getResponseBody() { return responseBody; }
    
    public void setEnvironment(String environment) { this.environment = environment; }
    public void setApplicationName(String applicationName) { this.applicationName = applicationName; }
    public void setRunType(String runType) { this.runType = runType; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }
    public void setExecutionTime(LocalDateTime executionTime) { this.executionTime = executionTime; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }
}