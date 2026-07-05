package com.allstate.prohub.pro_test.service;

import com.allstate.prohub.pro_test.config.ServiceModuleConfig;
import com.allstate.prohub.pro_test.entity.ApiComparisonPair;
import com.allstate.prohub.pro_test.repository.ApiComparisonRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.skyscreamer.jsonassert.JSONCompare;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.skyscreamer.jsonassert.JSONCompareResult;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DiffEngineService {

    private final ApiComparisonRepository repository;
    private boolean isRunning = false;
    private int totalRequests = 0;
    private int processedRequests = 0;
    private LocalDateTime lastSuiteStartTime;
    private LocalDateTime lastSuiteEndTime;

    public DiffEngineService(ApiComparisonRepository repository) {
        this.repository = repository;
    }

    public boolean isRunning() { return isRunning; }
    public int getTotalRequests() { return totalRequests; }
    public int getProcessedRequests() { return processedRequests; }
    public int getProgressPercent() { return totalRequests == 0 ? 0 : (int) (((double) processedRequests / totalRequests) * 100); }
    public List<ApiComparisonPair> getAllPairs() { return repository.findAll(); }
    public void purgeAllRecords() { repository.deleteAll(); this.lastSuiteStartTime = null; this.lastSuiteEndTime = null; }

    @Async
    public void executeMultiEndpointSuite(String srcEnv, String tgtEnv, String appModule, String username) throws Exception {
        this.isRunning = true;
        this.processedRequests = 0;
        this.lastSuiteStartTime = LocalDateTime.now();
        repository.deleteAll();

        // Load request files from resources
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        String locationPattern = "classpath:api-requests/" + appModule + "/**/*.json";
        Resource[] resources = resolver.getResources(locationPattern);
        
        // Limit to first 50 request files for quick testing (change to 500 for full test)
        int requestCount = Math.min(resources.length, 50);
        System.out.println("📋 Loaded " + requestCount + " request files from resources");

        // Define faker endpoints to POST request bodies to
        String[] fakerEndpoints = {
            "https://jsonplaceholder.typicode.com/posts",
            "https://jsonplaceholder.typicode.com/comments",
            "https://reqres.in/api/users"
        };

        this.totalRequests = requestCount * fakerEndpoints.length;
        System.out.println("🎯 Total API calls to make: " + this.totalRequests);

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(15))
                .build();
        ObjectMapper mapper = new ObjectMapper();

        // Process each request file
        for (int i = 0; i < requestCount; i++) {
            Resource resource = resources[i];
            String requestBodyJson;
            
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                requestBodyJson = reader.lines().collect(Collectors.joining("\n"));
            } catch (Exception e) {
                System.err.println("❌ Failed to read request file [" + resource.getFilename() + "]: " + e.getMessage());
                this.processedRequests += fakerEndpoints.length;
                continue;
            }

            String fileName = resource.getFilename();

            // POST each request body to different endpoints for comparison
            for (int j = 0; j < fakerEndpoints.length; j++) {
                String endpoint = fakerEndpoints[j];
                String endpointName = extractEndpoint(endpoint);
                
                try {
                    // First POST - Source Environment
                    HttpResponse<String> srcResponse = executePostApiCall(client, endpoint, requestBodyJson, 10);
                    String sourceResponseBody = srcResponse.body();

                    // Second POST - Target Environment (same endpoint, testing consistency)
                    HttpResponse<String> tgtResponse = executePostApiCall(client, endpoint, requestBodyJson, 10);
                    String targetResponseBody = tgtResponse.body();

                    // Check size limits (2MB = 2097152 bytes)
                    if (sourceResponseBody.getBytes(StandardCharsets.UTF_8).length > 2097152 ||
                        targetResponseBody.getBytes(StandardCharsets.UTF_8).length > 2097152) {
                        sourceResponseBody = truncatePayload(sourceResponseBody, 1500000);
                        targetResponseBody = truncatePayload(targetResponseBody, 1500000);
                    }

                    ApiComparisonPair pair = new ApiComparisonPair();
                    pair.setApplicationModule("POST " + endpointName + " - Request: " + fileName);
                    pair.setSourceEnv(srcEnv);
                    pair.setTargetEnv(tgtEnv);
                    pair.setSourceRequestBody(requestBodyJson);
                    pair.setTargetRequestBody(requestBodyJson);
                    pair.setSourceStatusCode(srcResponse.statusCode());
                    pair.setTargetStatusCode(tgtResponse.statusCode());
                    pair.setSourceResponseBody(sourceResponseBody);
                    pair.setTargetResponseBody(targetResponseBody);

                    evaluateDiff(pair);
                    repository.save(pair);

                    this.processedRequests++;

                    // Rate limiting: 30-50ms delay to avoid API throttling
                    Thread.sleep(30);

                } catch (Exception e) {
                    System.err.println("❌ Error posting to [" + endpointName + "] with [" + fileName + "]: " + e.getMessage());
                    this.processedRequests++;
                }
            }

            // Log progress every 50 requests
            if ((i + 1) % 50 == 0) {
                System.out.println("📊 Progress: Processed " + (i + 1) + "/" + requestCount + " request files");
            }
        }

        this.lastSuiteEndTime = LocalDateTime.now();
        long durationMs = java.time.Duration.between(lastSuiteStartTime, lastSuiteEndTime).toMillis();
        System.out.println("✅ Test Suite Complete! Total calls: " + this.processedRequests + " in " + durationMs + "ms");
        this.isRunning = false;
    }

    private HttpResponse<String> executePostApiCall(HttpClient client, String url, String requestBody, int timeoutSeconds) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .timeout(java.time.Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("User-Agent", "ProHub-Regression-Tester/1.0")
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String extractEndpoint(String url) {
        String[] parts = url.split("/");
        return parts.length > 0 ? parts[parts.length - 1].split("\\?")[0] : "unknown";
    }

    private String modifyApiUrl(String baseUrl, String variation) {
        // Method kept for backward compatibility but no longer used
        return baseUrl;
    }

    private String truncatePayload(String payload, int maxBytes) {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) {
            return payload;
        }
        return new String(bytes, 0, maxBytes, StandardCharsets.UTF_8) + "...}";
    }

    private String generateOAuthToken(ServiceModuleConfig config, String env) {
        if (config == null || config.getAuth() == null || !config.getAuth().isEnabled()) return null;
        var envAuth = config.getAuth().getEnvironments().get(env);
        if (envAuth == null) return null;

        try {
            HttpClient client = HttpClient.newHttpClient();
            ObjectMapper mapper = new ObjectMapper();

            // STEP 1: Login
            HttpRequest r1 = HttpRequest.newBuilder().uri(URI.create(envAuth.getStep1Url()))
                    .POST(HttpRequest.BodyPublishers.ofString(envAuth.getStep1Body())).header("Content-Type", "application/json").build();
            String s1 = client.send(r1, HttpResponse.BodyHandlers.ofString()).body();
            String accessId = mapper.readTree(s1).get("clientAccessId").asText();

            // STEP 2: Credentials
            HttpRequest r2 = HttpRequest.newBuilder().uri(URI.create(envAuth.getStep2Url()))
                    .POST(HttpRequest.BodyPublishers.ofString("{\"accessId\":\"" + accessId + "\"}"))
                    .header("Content-Type", "application/json").build();
            String s2 = client.send(r2, HttpResponse.BodyHandlers.ofString()).body();
            JsonNode dNode = mapper.readTree(s2).get("data");
            String cId = dNode.get("clientId").asText();
            String cSec = dNode.get("clientSecret").asText();

            // STEP 3: OAuth
            String s3Body = "grant_type=client_credentials&client_id=" + cId + "&client_secret=" + cSec + "&scope=read";
            HttpRequest r3 = HttpRequest.newBuilder().uri(URI.create(envAuth.getStep3Url()))
                    .POST(HttpRequest.BodyPublishers.ofString(s3Body)).header("Content-Type", "application/x-www-form-urlencoded").build();
            String s3 = client.send(r3, HttpResponse.BodyHandlers.ofString()).body();

            return mapper.readTree(s3).get("access_token").asText();
        } catch (Exception e) {
            System.err.println("⚠️ Auth compilation error on [" + env + "]: " + e.getMessage());
            return null;
        }
    }

    private void evaluateDiff(ApiComparisonPair pair) {
        if (pair.getSourceStatusCode() != pair.getTargetStatusCode()) {
            pair.setMatched(false);
            pair.setDiffMessage("Status Mismatch: Source=" + pair.getSourceStatusCode() + ", Target=" + pair.getTargetStatusCode());
            return;
        }
        try {
            JSONCompareResult result = JSONCompare.compareJSON(pair.getSourceResponseBody(), pair.getTargetResponseBody(), JSONCompareMode.LENIENT);
            pair.setMatched(result.passed());
            pair.setDiffMessage(result.passed() ? "Identical Match" : result.getMessage());
        } catch (Exception e) {
            pair.setMatched(false);
            pair.setDiffMessage("Parsing Fault: " + e.getMessage());
        }
    }

    private ServiceModuleConfig loadModuleConfiguration(String appModule) {
        try {
            Yaml yaml = new Yaml();
            Resource resource = new PathMatchingResourcePatternResolver().getResource("classpath:api-configs/" + appModule + ".yaml");
            try (InputStream in = resource.getInputStream()) {
                return yaml.loadAs(in, ServiceModuleConfig.class);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Could not load YAML definition: " + e.getMessage());
            return null;
        }
    }

    public Map<String, Object> getMetricsSummary() {
        List<ApiComparisonPair> all = repository.findAll();
        Map<String, Object> m = new HashMap<>();
        long total = all.size();
        long matched = all.stream().filter(ApiComparisonPair::isMatched).count();

        m.put("total", total);
        m.put("matched", matched);
        m.put("mismatched", total - matched);
        m.put("c2xx", all.stream().filter(p -> p.getSourceStatusCode() >= 200 && p.getSourceStatusCode() < 300 && p.getTargetStatusCode() >= 200 && p.getTargetStatusCode() < 300).count());
        m.put("c4xx", all.stream().filter(p -> (p.getSourceStatusCode() >= 400 && p.getSourceStatusCode() < 500) || (p.getTargetStatusCode() >= 400 && p.getTargetStatusCode() < 500)).count());
        m.put("c5xx", all.stream().filter(p -> (p.getSourceStatusCode() >= 500 && p.getSourceStatusCode() < 600) || (p.getTargetStatusCode() >= 500 && p.getTargetStatusCode() < 600)).count());
        m.put("startTime", lastSuiteStartTime);
        m.put("endTime", lastSuiteEndTime);
        return m;
    }
}