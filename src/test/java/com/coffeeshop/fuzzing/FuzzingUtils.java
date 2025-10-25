package com.coffeeshop.fuzzing;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Utility class for fuzzing tests
 */
public class FuzzingUtils {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    // Common security patterns to detect in responses
    private static final List<Pattern> SECURITY_PATTERNS = Arrays.asList(
        // SQL error patterns
        Pattern.compile("(?i)sql.*error", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)ora-\\d+", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)mysql.*error", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)postgresql.*error", Pattern.CASE_INSENSITIVE),
        
        // Stack trace patterns
        Pattern.compile("(?i)exception.*at.*\\(.*\\.java:\\d+\\)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)caused by:", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)\\s+at\\s+[\\w\\.]+\\([\\w\\.]+\\.java:\\d+\\)", Pattern.CASE_INSENSITIVE),
        
        // Path disclosure patterns
        Pattern.compile("(?i)[a-z]:\\\\[^\\s]*", Pattern.CASE_INSENSITIVE), // Windows paths
        Pattern.compile("(?i)/[a-z]+/[^\\s]*", Pattern.CASE_INSENSITIVE), // Unix paths
        
        // Database schema information
        Pattern.compile("(?i)table.*doesn't exist", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)column.*not found", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)relation.*does not exist", Pattern.CASE_INSENSITIVE),
        
        // Server information disclosure
        Pattern.compile("(?i)apache.*version", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)nginx.*version", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)tomcat.*version", Pattern.CASE_INSENSITIVE),
        
        // Application framework errors
        Pattern.compile("(?i)springframework", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)hibernate", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)jackson", Pattern.CASE_INSENSITIVE)
    );
    
    /**
     * Checks if a response contains security-sensitive information
     */
    public static boolean containsSecurityIssue(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return false;
        }
        
        return SECURITY_PATTERNS.stream()
            .anyMatch(pattern -> pattern.matcher(responseBody).find());
    }
    
    /**
     * Checks if a response contains security-sensitive information
     */
    public static boolean containsSecurityIssue(MvcResult result) throws Exception {
        String responseBody = result.getResponse().getContentAsString();
        return containsSecurityIssue(responseBody);
    }
    
    /**
     * Validates that a response is safe (doesn't contain sensitive information)
     */
    public static void assertResponseIsSafe(String responseBody, String testContext) {
        if (containsSecurityIssue(responseBody)) {
            throw new AssertionError(
                String.format("Security issue detected in response for test: %s. Response: %s", 
                    testContext, responseBody)
            );
        }
    }
    
    /**
     * Validates that a response is safe (doesn't contain sensitive information)
     */
    public static void assertResponseIsSafe(MvcResult result, String testContext) throws Exception {
        String responseBody = result.getResponse().getContentAsString();
        assertResponseIsSafe(responseBody, testContext);
    }
    
    /**
     * Checks if HTTP status code indicates a server error
     */
    public static boolean isServerError(int statusCode) {
        return statusCode >= 500 && statusCode < 600;
    }
    
    /**
     * Checks if HTTP status code indicates a client error
     */
    public static boolean isClientError(int statusCode) {
        return statusCode >= 400 && statusCode < 500;
    }
    
    /**
     * Checks if HTTP status code indicates success
     */
    public static boolean isSuccess(int statusCode) {
        return statusCode >= 200 && statusCode < 300;
    }
    
    /**
     * Validates that server errors don't leak sensitive information
     */
    public static void validateServerErrorResponse(MvcResult result, String testContext) throws Exception {
        int status = result.getResponse().getStatus();
        String responseBody = result.getResponse().getContentAsString();
        
        if (isServerError(status)) {
            // Server errors should not contain sensitive information
            assertResponseIsSafe(responseBody, testContext + " (Server Error)");
            
            // Server errors should have generic error messages
            if (responseBody.length() > 1000) {
                throw new AssertionError(
                    String.format("Server error response too verbose for test: %s. Length: %d", 
                        testContext, responseBody.length())
                );
            }
        }
    }
    
    /**
     * Validates response time is reasonable (not indicating DoS vulnerability)
     */
    public static void validateResponseTime(long startTime, long endTime, String testContext) {
        long responseTime = endTime - startTime;
        long maxResponseTime = 30000; // 30 seconds max
        
        if (responseTime > maxResponseTime) {
            throw new AssertionError(
                String.format("Response time too slow for test: %s. Time: %dms", 
                    testContext, responseTime)
            );
        }
    }
    
    /**
     * Converts object to JSON string for testing
     */
    public static String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert object to JSON", e);
        }
    }
    
    /**
     * Converts JSON string to object for testing
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert JSON to object", e);
        }
    }
    
    /**
     * Checks if a string is potentially malicious
     */
    public static boolean isPotentiallyMalicious(String input) {
        if (input == null) return false;
        
        String lowerInput = input.toLowerCase();
        
        // Check for common attack patterns
        return lowerInput.contains("script") ||
               lowerInput.contains("javascript:") ||
               lowerInput.contains("drop table") ||
               lowerInput.contains("union select") ||
               lowerInput.contains("../") ||
               lowerInput.contains("..\\") ||
               lowerInput.contains("etc/passwd") ||
               lowerInput.contains("system32") ||
               lowerInput.contains("cmd.exe") ||
               lowerInput.contains("/bin/") ||
               lowerInput.contains("whoami") ||
               lowerInput.contains("cat ") ||
               lowerInput.contains("ls -") ||
               lowerInput.contains("dir ") ||
               input.contains("\0") || // Null byte
               input.length() > 10000; // Suspiciously long input
    }
    
    /**
     * Sanitizes test input for logging (removes potentially harmful content)
     */
    public static String sanitizeForLogging(String input) {
        if (input == null) return "null";
        
        // Truncate very long strings
        if (input.length() > 200) {
            input = input.substring(0, 200) + "... (truncated)";
        }
        
        // Remove control characters
        input = input.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "?");
        
        // Escape HTML/XML characters for safe logging
        input = input.replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("&", "&amp;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#x27;");
        
        return input;
    }
    
    /**
     * Creates a test context string for better error reporting
     */
    public static String createTestContext(String testMethod, Object... params) {
        StringBuilder context = new StringBuilder(testMethod);
        if (params.length > 0) {
            context.append(" with params: ");
            for (int i = 0; i < params.length; i++) {
                if (i > 0) context.append(", ");
                context.append(sanitizeForLogging(String.valueOf(params[i])));
            }
        }
        return context.toString();
    }
}
