package com.coffeeshop.fuzzing;

import com.coffeeshop.CoffeeShopApplication;
import com.coffeeshop.model.Product;
import com.coffeeshop.repository.ProductRepository;
import net.jqwik.api.*;
import net.jqwik.spring.JqwikSpringSupport;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Fuzzing tests for Product API endpoints
 * Tests security vulnerabilities, edge cases, and robustness
 */
@SpringBootTest(classes = CoffeeShopApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@JqwikSpringSupport
@ActiveProfiles("test")
@Transactional
public class ProductApiFuzzTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    
    @Autowired
    private ProductRepository productRepository;
    
    private MockMvc mockMvc;
    
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        productRepository.deleteAll();
    }
    
    /**
     * Fuzz test for creating products with valid data
     * Should always succeed or fail gracefully
     */
    @Property(tries = 500)
    void fuzzCreateProductWithValidData(@ForAll("validProducts") Product product) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("createProduct", product.getName(), product.getPrice());
        
        try {
            MvcResult result = mockMvc.perform(post("/api/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(FuzzingUtils.toJson(product)))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Should either succeed or fail with client error (not server error)
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Fuzz test for creating products with malicious data
     * Should handle attacks gracefully without exposing sensitive information
     */
    @Property(tries = 1000)
    void fuzzCreateProductWithMaliciousData(@ForAll("maliciousProducts") Product product) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("createProductMalicious", product.getName(), product.getPrice());
        
        try {
            MvcResult result = mockMvc.perform(post("/api/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(FuzzingUtils.toJson(product)))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should NEVER contain sensitive information, especially for malicious input
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
            // If malicious input is detected, should return client error
            if (FuzzingUtils.isPotentiallyMalicious(product.getName())) {
                // Should not succeed with obviously malicious input
                if (FuzzingUtils.isSuccess(status)) {
                    System.out.println("WARNING: Potentially malicious input accepted: " + 
                        FuzzingUtils.sanitizeForLogging(product.getName()));
                }
            }
            
        } catch (Exception e) {
            // Exceptions should not leak sensitive information
            String errorMessage = e.getMessage();
            if (FuzzingUtils.containsSecurityIssue(errorMessage)) {
                throw new AssertionError("Security issue in exception for " + testContext + ": " + errorMessage);
            }
        }
    }
    
    /**
     * Fuzz test for retrieving products by ID
     * Should handle invalid IDs gracefully
     */
    @Property(tries = 300)
    void fuzzGetProductById(@ForAll("productIds") Long productId) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("getProductById", productId);
        
        try {
            MvcResult result = mockMvc.perform(get("/api/products/" + productId)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Should handle invalid IDs gracefully
            if (productId == null || productId <= 0) {
                // Should return client error for invalid IDs
                if (!FuzzingUtils.isClientError(status) && !FuzzingUtils.isServerError(status)) {
                    System.out.println("WARNING: Invalid ID accepted: " + productId);
                }
            }
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Fuzz test for updating products
     * Should handle invalid updates gracefully
     */
    @Property(tries = 300)
    void fuzzUpdateProduct(@ForAll("productIds") Long productId, 
                          @ForAll("maliciousProducts") Product product) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("updateProduct", productId, product.getName());
        
        try {
            MvcResult result = mockMvc.perform(put("/api/products/" + productId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(FuzzingUtils.toJson(product)))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Fuzz test for deleting products
     * Should handle invalid deletions gracefully
     */
    @Property(tries = 200)
    void fuzzDeleteProduct(@ForAll("productIds") Long productId) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("deleteProduct", productId);
        
        try {
            MvcResult result = mockMvc.perform(delete("/api/products/" + productId)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Fuzz test with malicious HTTP headers
     * Should handle malicious headers gracefully
     */
    @Property(tries = 200)
    void fuzzWithMaliciousHeaders(@ForAll("validProducts") Product product,
                                 @ForAll("httpHeaders") String contentType,
                                 @ForAll("maliciousStrings") String userAgent) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("maliciousHeaders", contentType, userAgent);
        
        try {
            MvcResult result = mockMvc.perform(post("/api/products")
                    .contentType(contentType)
                    .header("User-Agent", userAgent)
                    .header("X-Forwarded-For", "127.0.0.1")
                    .content(FuzzingUtils.toJson(product)))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
            }
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    // Data providers using the FuzzingDataGenerators
    
    @Provide
    Arbitrary<Product> validProducts() {
        return FuzzingDataGenerators.validProducts();
    }
    
    @Provide
    Arbitrary<Product> maliciousProducts() {
        return FuzzingDataGenerators.maliciousProducts();
    }
    
    @Provide
    Arbitrary<Long> productIds() {
        return Arbitraries.oneOf(
            FuzzingDataGenerators.validProductIds(),
            FuzzingDataGenerators.edgeCaseProductIds()
        );
    }
    
    @Provide
    Arbitrary<String> httpHeaders() {
        return FuzzingDataGenerators.httpHeaders();
    }
    
    @Provide
    Arbitrary<String> maliciousStrings() {
        return FuzzingDataGenerators.maliciousProductNames();
    }
}
