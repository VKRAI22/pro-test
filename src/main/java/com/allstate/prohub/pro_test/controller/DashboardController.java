package com.allstate.prohub.pro_test.controller;

import com.allstate.prohub.pro_test.dto.UserSession;
import com.allstate.prohub.pro_test.entity.ApiComparisonPair;
import com.allstate.prohub.pro_test.service.DiffEngineService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/")
public class DashboardController {

    private final DiffEngineService diffService;

    public DashboardController(DiffEngineService diffService) {
        this.diffService = diffService;
    }

    @GetMapping
    public String showDashboard(HttpSession session, Model model) {
        UserSession user = (UserSession) session.getAttribute("USER_SESSION");
        if (user == null) {
            return "login";
        }

        model.addAttribute("username", user.getUsername());
        model.addAttribute("pairs", diffService.getAllPairs());
        model.addAttribute("metrics", diffService.getMetricsSummary());
        return "dashboard";
    }

    @PostMapping("/login")
    public String handleLogin(@RequestParam String username, @RequestParam String password, HttpSession session) {
        diffService.purgeAllRecords();
        session.setAttribute("USER_SESSION", new UserSession(username, password));
        return "redirect:/";
    }

    @PostMapping("/compare-live")
    public String triggerRegressionSuite(
            @RequestParam String sourceEnv,
            @RequestParam String targetEnv,
            @RequestParam String appModule,
            HttpSession session,
            Model model) {

        UserSession user = (UserSession) session.getAttribute("USER_SESSION");
        if (user != null) {
            try {
                // Delegate scanning and API hitting entirely to the service layer
                diffService.executeMultiEndpointSuite(sourceEnv, targetEnv, appModule, user.getUsername());
            } catch (Exception e) {
                model.addAttribute("error", "Failed to process suite files: " + e.getMessage());
            }
        }
        return "redirect:/";
    }

    @PostMapping("/reset")
    public String manualReset() {
        diffService.purgeAllRecords();
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        diffService.purgeAllRecords();
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/filter-pairs")
    @ResponseBody
    public List<ApiComparisonPair> filterPairs(@RequestParam String type) {
        List<ApiComparisonPair> all = diffService.getAllPairs();
        
        return switch(type) {
            case "passed" -> all.stream().filter(ApiComparisonPair::isMatched).toList();
            case "mismatched" -> all.stream().filter(p -> !p.isMatched()).toList();
            case "2xx" -> all.stream()
                    .filter(p -> p.getSourceStatusCode() >= 200 && p.getSourceStatusCode() < 300 &&
                                 p.getTargetStatusCode() >= 200 && p.getTargetStatusCode() < 300)
                    .toList();
            case "4xx" -> all.stream()
                    .filter(p -> (p.getSourceStatusCode() >= 400 && p.getSourceStatusCode() < 500) ||
                                 (p.getTargetStatusCode() >= 400 && p.getTargetStatusCode() < 500))
                    .toList();
            case "5xx" -> all.stream()
                    .filter(p -> (p.getSourceStatusCode() >= 500 && p.getSourceStatusCode() < 600) ||
                                 (p.getTargetStatusCode() >= 500 && p.getTargetStatusCode() < 600))
                    .toList();
            default -> all;
        };
    }

    // Add this endpoint inside your DashboardController class
    @GetMapping("/download-report")
    public void downloadReport(HttpSession response, HttpServletResponse responseOut) throws IOException {
        // 1. Secure context details
        UserSession user = (UserSession) response.getAttribute("USER_SESSION");
        String operator = (user != null) ? user.getUsername() : "SYSTEM_AUTOMATION";

        // 2. Fetch metrics summary and evaluation dataset
        Map<String, Object> metrics = diffService.getMetricsSummary();
        List<ApiComparisonPair> pairs = diffService.getAllPairs();

        // 3. Set up file headers for standard browser attachments
        responseOut.setContentType("text/csv");
        responseOut.setHeader("Content-Disposition", "attachment; filename=api_regression_report.csv");

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

        try (PrintWriter writer = responseOut.getWriter()) {
            // --- SECTION A: METRICS SUMMARY HEADER BLOCK ---
            writer.println("=== REGRESSION SUITE EXECUTION SUMMARY ===");
            writer.println("Triggered By," + operator);

            LocalDateTime start = (LocalDateTime) metrics.get("startTime");
            LocalDateTime end = (LocalDateTime) metrics.get("endTime");
            writer.println("Suite Start Time," + (start != null ? start.format(formatter) : "N/A"));
            writer.println("Suite End Time," + (end != null ? end.format(formatter) : "N/A"));

            // Grab context parameters directly from the first pair if available
            if (!pairs.isEmpty()) {
                writer.println("Source Environment," + pairs.get(0).getSourceEnv());
                writer.println("Target Boundary," + pairs.get(0).getTargetEnv());
            }

            writer.println(); // Structural spacer row
            writer.println("METRIC KEY,COUNTER VALUE");
            writer.println("Total Tests Run," + metrics.get("total"));
            writer.println("Total Passed Components," + metrics.get("matched"));
            writer.println("Total Mismatched Faults," + metrics.get("mismatched"));
            writer.println("200 OK Status Matches," + metrics.get("c200"));
            writer.println("4xx Client Side Deviations," + metrics.get("c4xx"));
            writer.println("5xx Target Server Outages," + metrics.get("c5xx"));

            writer.println(); // Structural spacer row
            writer.println("=========================================================");
            writer.println(); // Structural spacer row

            // --- SECTION B: DETAILED GRANULAR LOGS ---
            writer.println("Module Path & Target,Source Env,Target Env,Source Code,Target Code,Status Match,Diff Message,Request Body,Source Response,Target Response");

            for (ApiComparisonPair pair : pairs) {
                writer.println(String.format("\"%s\",\"%s\",\"%s\",%d,%d,%b,\"%s\",\"%s\",\"%s\",\"%s\"",
                        escapeCsv(pair.getApplicationModule()),
                        escapeCsv(pair.getSourceEnv()),
                        escapeCsv(pair.getTargetEnv()),
                        pair.getSourceStatusCode(),
                        pair.getTargetStatusCode(),
                        pair.isMatched(),
                        escapeCsv(pair.getDiffMessage()),
                        escapeCsv(pair.getSourceRequestBody()),
                        escapeCsv(pair.getSourceResponseBody()),
                        escapeCsv(pair.getTargetResponseBody())
                ));
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"");
    }

    @GetMapping("/suite-progress")
    @ResponseBody // Returns raw JSON data instead of a Thymeleaf view
    public Map<String, Object> getSuiteProgress() {
        Map<String, Object> status = new HashMap<>();
        status.put("running", diffService.isRunning());
        status.put("current", diffService.getProcessedRequests());
        status.put("total", diffService.getTotalRequests());
        status.put("percent", diffService.getProgressPercent());
        return status;
    }
}