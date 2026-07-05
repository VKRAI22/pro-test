package com.allstate.prohub.pro_test.model;

import lombok.Data;

@Data
public class ComparisonPair {
    private String applicationModule;
    private String sourceEnv;
    private String targetEnv;
    private int sourceStatusCode;
    private int targetStatusCode;
    private String sourceRequestBody;
    private String targetRequestBody;
    private String sourceResponseBody;
    private String targetResponseBody;
    private boolean isMatched;
    private String diffMessage;

}