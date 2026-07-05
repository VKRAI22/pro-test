package com.allstate.prohub.pro_test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class DirectPayloadGenerator {

    public static void main(String[] args) {
        // Relative path pointing directly to your local resources folder
        String targetPath = "src/main/resources/api-requests/Identity-Service/api-v2-secure-fetch/";

        // Ensure the directory structure exists
        File directory = new File(targetPath);
        if (!directory.exists()) {
            boolean created = directory.mkdirs();
            if (created) {
                System.out.println("📁 Created target directory path...");
            }
        }

        try {
            for (int i = 1; i <= 500; i++) {
                // Varying parameters dynamically across the 100 files
                String region = (i % 3 == 0) ? "WEST" : (i % 5 == 0) ? "CRITICAL_CORE" : "EAST";
                String tokenType = (i == 2 || i == 12 || i == 92) ? "InvalidType" : "Bearer";
                String txnType = (i == 5 || i == 50 || i == 95) ? "TIMEOUT-TRIGGER" : "90" + (210 + i);

                // Constructing the JSON payload string
                String jsonContent = String.format(
                    "{\n" +
                    "  \"transactionId\": \"TXN-%s-88A\",\n" +
                    "  \"clientTimestamp\": \"2026-06-28T19:20:%02dZ\",\n" +
                    "  \"authContext\": {\n" +
                    "    \"tokenType\": \"%s\",\n" +
                    "    \"scopes\": [\"read:profile\", \"write:secure_fetch\"]\n" +
                    "  },\n" +
                    "  \"meta\": {\n" +
                    "    \"region\": \"%s\",\n" +
                    "    \"environment\": \"Staging\"\n" +
                    "  }\n" +
                    "}", 
                    txnType, (i % 60), tokenType, region
                );

                // Write the file directly to the disk
                File file = new File(directory, "request" + i + ".json");
                try (FileWriter writer = new FileWriter(file)) {
                    writer.write(jsonContent);
                }
            }

            System.out.println("🚀 Success! Wrote 100 JSON files directly into: " + directory.getAbsolutePath());

        } catch (IOException e) {
            System.err.println("❌ Failed to write payloads to disk: " + e.getMessage());
        }
    }
}