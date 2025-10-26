package com.coffeeshop.service;

import com.coffeeshop.model.Order;
import com.coffeeshop.model.Order.OrderStatus;
import com.coffeeshop.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class OrderService {
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private OrderMonitoringService orderMonitoringService;
    
    public Order createOrder(Order order) {
        if (order.getCustomerName() == null || order.getCustomerName().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be null or empty");
        }
        if (order.getDrink() == null || order.getDrink().trim().isEmpty()) {
            throw new IllegalArgumentException("Drink cannot be null or empty");
        }
        if (order.getQuantity() == null || order.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        
        Order savedOrder = orderRepository.save(order);
        
        // Track order creation for monitoring
        orderMonitoringService.trackOrderCreated(savedOrder);
        
        return savedOrder;
    }
    
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
    
    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }
    
    public Order updateOrderStatus(Long id, OrderStatus status) {
        Optional<Order> orderOpt = orderRepository.findById(id);
        if (orderOpt.isEmpty()) {
            throw new IllegalArgumentException("Order not found with ID: " + id);
        }
        
        Order order = orderOpt.get();
        OrderStatus oldStatus = order.getStatus();
        order.setStatus(status);
        Order savedOrder = orderRepository.save(order);
        
        // Track if order was delivered
        if (status == OrderStatus.DELIVERED && oldStatus != OrderStatus.DELIVERED) {
            orderMonitoringService.trackOrderDelivered(savedOrder);
        }
        
        return savedOrder;
    }
    
    public void deleteOrder(Long id) {
        if (!orderRepository.existsById(id)) {
            throw new IllegalArgumentException("Order not found with ID: " + id);
        }
        orderRepository.deleteById(id);
    }
}
