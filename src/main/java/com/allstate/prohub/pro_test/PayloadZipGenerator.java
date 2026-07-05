package com.allstate.prohub.pro_test;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class PayloadZipGenerator {

    public static void main(String[] args) {
        String zipFileName = "api-regression-payloads.zip";

        try (FileOutputStream fos = new FileOutputStream(zipFileName);
             ZipOutputStream zos = new ZipOutputStream(fos)) {

            for (int i = 1; i <= 100; i++) {
                // Varying parameters dynamically across the 100 requests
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

                // Create a nested file structure inside the ZIP matching your exact resource layout
                String zipPath = "api-requests/Identity-Service/api-v2-secure-fetch/request" + i + ".json";
                ZipEntry entry = new ZipEntry(zipPath);
                zos.putNextEntry(entry);

                // Write bytes out to zip compression engine buffer
                zos.write(jsonContent.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            System.out.println("🚀 Success! Generated " + zipFileName + " with 100 sequenced JSON files.");

        } catch (IOException e) {
            System.err.println("❌ Failed to compile payload zip bundle: " + e.getMessage());
        }
    }
}