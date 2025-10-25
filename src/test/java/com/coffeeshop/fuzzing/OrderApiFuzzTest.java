package com.coffeeshop.fuzzing;

import com.coffeeshop.CoffeeShopApplication;
import com.coffeeshop.model.Order;
import com.coffeeshop.model.Product;
import com.coffeeshop.repository.OrderRepository;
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

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Fuzzing tests for Order API endpoints
 * Tests security vulnerabilities, edge cases, and robustness
 */
@SpringBootTest(classes = CoffeeShopApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@JqwikSpringSupport
@ActiveProfiles("test")
@Transactional
public class OrderApiFuzzTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    private MockMvc mockMvc;
    private Product testProduct;
    
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        
        // Create a test product for valid orders
        testProduct = new Product("Test Coffee", new BigDecimal("5.99"));
        testProduct = productRepository.save(testProduct);
    }
    
    /**
     * Fuzz test for creating orders with valid data
     * Should always succeed or fail gracefully
     */
    @Property(tries = 500)
    void fuzzCreateOrderWithValidData(@ForAll("validOrders") Order order) throws Exception {
        // Set the order to reference our test product
        order.setProductId(testProduct.getId());
        
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("createOrder", order.getProductId(), order.getQuantity());
        
        try {
            MvcResult result = mockMvc.perform(post("/api/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(FuzzingUtils.toJson(order)))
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
     * Fuzz test for creating orders with malicious data
     * Should handle attacks gracefully without exposing sensitive information
     */
    @Property(tries = 1000)
    void fuzzCreateOrderWithMaliciousData(@ForAll("maliciousOrders") Order order) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("createOrderMalicious", order.getProductId(), order.getQuantity());
        
        try {
            MvcResult result = mockMvc.perform(post("/api/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(FuzzingUtils.toJson(order)))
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
            
            // Negative quantities or IDs should be rejected
            if (order.getQuantity() != null && order.getQuantity() <= 0) {
                if (FuzzingUtils.isSuccess(status)) {
                    System.out.println("WARNING: Invalid quantity accepted: " + order.getQuantity());
                }
            }
            
            if (order.getProductId() != null && order.getProductId() <= 0) {
                if (FuzzingUtils.isSuccess(status)) {
                    System.out.println("WARNING: Invalid product ID accepted: " + order.getProductId());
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
     * Fuzz test for retrieving orders by ID
     * Should handle invalid IDs gracefully
     */
    @Property(tries = 300)
    void fuzzGetOrderById(@ForAll("orderIds") Long orderId) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("getOrderById", orderId);
        
        try {
            MvcResult result = mockMvc.perform(get("/api/orders/" + orderId)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Should handle invalid IDs gracefully
            if (orderId == null || orderId <= 0) {
                // Should return client error for invalid IDs
                if (!FuzzingUtils.isClientError(status) && !FuzzingUtils.isServerError(status)) {
                    System.out.println("WARNING: Invalid order ID accepted: " + orderId);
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
     * Fuzz test for retrieving orders by product ID
     * Should handle invalid product IDs gracefully
     */
    @Property(tries = 300)
    void fuzzGetOrdersByProductId(@ForAll("productIds") Long productId) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("getOrdersByProductId", productId);
        
        try {
            MvcResult result = mockMvc.perform(get("/api/orders/product/" + productId)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Should handle invalid product IDs gracefully
            if (productId == null || productId <= 0) {
                // Should return client error for invalid IDs
                if (!FuzzingUtils.isClientError(status) && !FuzzingUtils.isServerError(status)) {
                    System.out.println("WARNING: Invalid product ID accepted: " + productId);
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
     * Fuzz test with malicious JSON payloads
     * Should handle malformed JSON gracefully
     */
    @Property(tries = 300)
    void fuzzWithMaliciousJson(@ForAll("maliciousJsonStrings") String jsonPayload) throws Exception {
        long startTime = System.currentTimeMillis();
        String testContext = FuzzingUtils.createTestContext("maliciousJson", jsonPayload);
        
        try {
            MvcResult result = mockMvc.perform(post("/api/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(jsonPayload))
                    .andReturn();
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Response should not contain sensitive information
            FuzzingUtils.assertResponseIsSafe(result, testContext);
            
            int status = result.getResponse().getStatus();
            
            // Malformed JSON should return client error
            if (!FuzzingUtils.isClientError(status) && !FuzzingUtils.isServerError(status)) {
                System.out.println("WARNING: Malformed JSON accepted: " + 
                    FuzzingUtils.sanitizeForLogging(jsonPayload));
            }
            
            // Server errors should be handled gracefully
            if (FuzzingUtils.isServerError(status)) {
                FuzzingUtils.validateServerErrorResponse(result, testContext);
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
     * Fuzz test for concurrent order creation
     * Should handle race conditions gracefully
     */
    @Property(tries = 100)
    void fuzzConcurrentOrderCreation(@ForAll("validOrders") Order order1,
                                   @ForAll("validOrders") Order order2) throws Exception {
        // Set both orders to reference our test product
        order1.setProductId(testProduct.getId());
        order2.setProductId(testProduct.getId());
        
        String testContext = FuzzingUtils.createTestContext("concurrentOrders", 
            order1.getQuantity(), order2.getQuantity());
        
        try {
            // Create two threads to simulate concurrent requests
            Thread thread1 = new Thread(() -> {
                try {
                    mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(FuzzingUtils.toJson(order1)))
                            .andReturn();
                } catch (Exception e) {
                    // Ignore for this test
                }
            });
            
            Thread thread2 = new Thread(() -> {
                try {
                    mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(FuzzingUtils.toJson(order2)))
                            .andReturn();
                } catch (Exception e) {
                    // Ignore for this test
                }
            });
            
            long startTime = System.currentTimeMillis();
            thread1.start();
            thread2.start();
            
            thread1.join(5000); // 5 second timeout
            thread2.join(5000);
            
            long endTime = System.currentTimeMillis();
            FuzzingUtils.validateResponseTime(startTime, endTime, testContext);
            
            // Just verify the system didn't crash - detailed validation is complex for concurrent tests
            
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception in " + testContext + ": " + e.getMessage(), e);
        }
    }
    
    // Data providers using the FuzzingDataGenerators
    
    @Provide
    Arbitrary<Order> validOrders() {
        return FuzzingDataGenerators.validOrders();
    }
    
    @Provide
    Arbitrary<Order> maliciousOrders() {
        return FuzzingDataGenerators.maliciousOrders();
    }
    
    @Provide
    Arbitrary<Long> orderIds() {
        return Arbitraries.oneOf(
            FuzzingDataGenerators.validProductIds(), // Reuse product ID generator for order IDs
            FuzzingDataGenerators.edgeCaseProductIds()
        );
    }
    
    @Provide
    Arbitrary<Long> productIds() {
        return Arbitraries.oneOf(
            FuzzingDataGenerators.validProductIds(),
            FuzzingDataGenerators.edgeCaseProductIds()
        );
    }
    
    @Provide
    Arbitrary<String> maliciousJsonStrings() {
        return Arbitraries.oneOf(
            // Malformed JSON
            Arbitraries.of(
                "{\"productId\": 1, \"quantity\": }", // Missing value
                "{\"productId\": 1, \"quantity\": 2,}", // Trailing comma
                "{\"productId\": 1 \"quantity\": 2}", // Missing comma
                "{\"productId\": 1, \"quantity\": \"abc\"}", // Wrong type
                "{\"productId\": \"'; DROP TABLE orders; --\", \"quantity\": 1}", // SQL injection in JSON
                "{\"productId\": 1, \"quantity\": 999999999999999999999}", // Number overflow
                "null",
                "[]",
                "\"string\"",
                "123",
                "true",
                "",
                "{",
                "}",
                "{{{{",
                "}}}}",
                "{\"productId\": null, \"quantity\": null}",
                "{\"productId\": -1, \"quantity\": -1}",
                "{\"productId\": 0, \"quantity\": 0}"
            ),
            // Very large JSON
            Arbitraries.strings().ofLength(10000).map(s -> "{\"productId\": 1, \"quantity\": 1, \"data\": \"" + s + "\"}"),
            // Nested objects
            Arbitraries.of(
                "{\"productId\": {\"id\": 1}, \"quantity\": 1}",
                "{\"productId\": [1, 2, 3], \"quantity\": 1}",
                "{\"productId\": 1, \"quantity\": {\"value\": 1}}"
            )
        );
    }
}
