package com.coffeeshop.service;

import com.coffeeshop.model.Order;
import com.coffeeshop.model.Product;
import com.coffeeshop.repository.OrderRepository;
import com.coffeeshop.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderMonitoringService {
    
    private static final int ALERT_THRESHOLD = 10;
    private static final int MONITORING_WINDOW_MINUTES = 5;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private MeterRegistry meterRegistry;
    
    private final Map<Long, AtomicLong> ordersPerProduct = new ConcurrentHashMap<>();
    private final Map<Long, Gauge> productGauges = new ConcurrentHashMap<>();
    private final Counter ordersTotalCounter;
    private final Counter orderThresholdExceededCounter;
    
    public OrderMonitoringService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.ordersTotalCounter = Counter.builder("orders_total")
                .description("Total number of orders")
                .register(meterRegistry);
        this.orderThresholdExceededCounter = Counter.builder("order_threshold_exceeded")
                .description("Number of times order threshold was exceeded")
                .register(meterRegistry);
    }
    
    public void trackOrder(Order order) {
        Long productId = order.getProductId();
        
        // Increment total orders counter
        ordersTotalCounter.increment();
        
        // Update orders per product counter
        ordersPerProduct.computeIfAbsent(productId, k -> new AtomicLong(0)).incrementAndGet();
        
        // Check if threshold is exceeded
        checkThreshold(productId);
    }
    
    private void checkThreshold(Long productId) {
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(MONITORING_WINDOW_MINUTES);
        Long orderCount = orderRepository.countByProductIdAndOrderTimeAfter(productId, fiveMinutesAgo);
        
        if (orderCount > ALERT_THRESHOLD) {
            orderThresholdExceededCounter.increment();
            System.out.println("ALERT: Product ID " + productId + " has exceeded threshold with " + orderCount + " orders in the last 5 minutes!");
        }
    }
    
    @Scheduled(fixedRate = 60000) // Run every minute
    public void updateMetrics() {
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(MONITORING_WINDOW_MINUTES);
        
        // Get all products and update their metrics
        productRepository.findAll().forEach(product -> {
            Long productId = product.getId();
            Long orderCount = orderRepository.countByProductIdAndOrderTimeAfter(productId, fiveMinutesAgo);
            
            // Create or update gauge for this product
            productGauges.computeIfAbsent(productId, id -> 
                Gauge.builder("orders_per_product_5min", () -> 
                    orderRepository.countByProductIdAndOrderTimeAfter(id, fiveMinutesAgo))
                    .description("Number of orders per product in the last 5 minutes")
                    .tag("product_id", id.toString())
                    .register(meterRegistry)
            );
        });
    }
    
    public long getOrderCountForProduct(Long productId) {
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(MONITORING_WINDOW_MINUTES);
        return orderRepository.countByProductIdAndOrderTimeAfter(productId, fiveMinutesAgo);
    }
}
