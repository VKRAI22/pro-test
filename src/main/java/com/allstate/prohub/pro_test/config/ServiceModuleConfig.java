package com.allstate.prohub.pro_test.config;

import java.util.List;
import java.util.Map;

public class ServiceModuleConfig {
    private String moduleName;
    private Map<String, String> globalHeaders;
    private AuthConfig auth;
    private List<EndpointConfig> endpoints;

    // Getters and Setters
    public String getModuleName() { return moduleName; }
    public void setModuleName(String moduleName) { this.moduleName = moduleName; }
    public Map<String, String> getGlobalHeaders() { return globalHeaders; }
    public void setGlobalHeaders(Map<String, String> globalHeaders) { this.globalHeaders = globalHeaders; }
    public AuthConfig getAuth() { return auth; }
    public void setAuth(AuthConfig auth) { this.auth = auth; }
    public List<EndpointConfig> getEndpoints() { return endpoints; }
    public void setEndpoints(List<EndpointConfig> endpoints) { this.endpoints = endpoints; }

    public static class AuthConfig {
        private boolean enabled;
        private Map<String, AuthEnvConfig> environments;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public Map<String, AuthEnvConfig> getEnvironments() { return environments; }
        public void setEnvironments(Map<String, AuthEnvConfig> environments) { this.environments = environments; }
    }

    public static class AuthEnvConfig {
        private String step1Url;
        private Map<String, String> step1Headers;
        private String step1Body;
        private String step2Url;
        private Map<String, String> step2Headers;
        private String step3Url;
        private Map<String, String> step3Headers;

        // Getters and Setters
        public String getStep1Url() { return step1Url; }
        public void setStep1Url(String step1Url) { this.step1Url = step1Url; }
        public Map<String, String> getStep1Headers() { return step1Headers; }
        public void setStep1Headers(Map<String, String> step1Headers) { this.step1Headers = step1Headers; }
        public String getStep1Body() { return step1Body; }
        public void setStep1Body(String step1Body) { this.step1Body = step1Body; }
        public String getStep2Url() { return step2Url; }
        public void setStep2Url(String step2Url) { this.step2Url = step2Url; }
        public Map<String, String> getStep2Headers() { return step2Headers; }
        public void setStep2Headers(Map<String, String> step2Headers) { this.step2Headers = step2Headers; }
        public String getStep3Url() { return step3Url; }
        public void setStep3Url(String step3Url) { this.step3Url = step3Url; }
        public Map<String, String> getStep3Headers() { return step3Headers; }
        public void setStep3Headers(Map<String, String> step3Headers) { this.step3Headers = step3Headers; }
    }

    public static class EndpointConfig {
        private String folderName;
        private String actualPath;
        private Map<String, String> headers;
        private Map<String, EndpointEnvConfig> environments;

        // Getters and Setters
        public String getFolderName() { return folderName; }
        public void setFolderName(String folderName) { this.folderName = folderName; }
        public String getActualPath() { return actualPath; }
        public void setActualPath(String actualPath) { this.actualPath = actualPath; }
        public Map<String, String> getHeaders() { return headers; }
        public void setHeaders(Map<String, String> headers) { this.headers = headers; }
        public Map<String, EndpointEnvConfig> getEnvironments() { return environments; }
        public void setEnvironments(Map<String, EndpointEnvConfig> environments) { this.environments = environments; }
    }

    public static class EndpointEnvConfig {
        private String baseUrl;
        private Map<String, String> headers;

        // Getters and Setters
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public Map<String, String> getHeaders() { return headers; }
        public void setHeaders(Map<String, String> headers) { this.headers = headers; }
    }
}