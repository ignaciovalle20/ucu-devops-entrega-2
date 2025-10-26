package com.coffeeshop.service;

import com.coffeeshop.model.Order;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class OrderMonitoringService {
    
    private final Counter ordersCreatedCounter;
    private final Counter ordersDeliveredCounter;
    
    public OrderMonitoringService(MeterRegistry meterRegistry) {
        this.ordersCreatedCounter = Counter.builder("coffee_orders_created_total")
                .description("Total number of coffee orders created")
                .register(meterRegistry);
        
        this.ordersDeliveredCounter = Counter.builder("coffee_orders_delivered_total")
                .description("Total number of coffee orders delivered")
                .register(meterRegistry);
    }
    
    public void trackOrderCreated(Order order) {
        ordersCreatedCounter.increment();
    }
    
    public void trackOrderDelivered(Order order) {
        ordersDeliveredCounter.increment();
    }
}
