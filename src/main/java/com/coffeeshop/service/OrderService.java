package com.coffeeshop.service;

import com.coffeeshop.model.Order;
import com.coffeeshop.model.Product;
import com.coffeeshop.repository.OrderRepository;
import com.coffeeshop.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class OrderService {
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private OrderMonitoringService orderMonitoringService;
    
    public Order createOrder(Order order) {
        if (order.getProductId() == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (order.getQuantity() == null || order.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        
        // Verify product exists
        Optional<Product> product = productRepository.findById(order.getProductId());
        if (product.isEmpty()) {
            throw new IllegalArgumentException("Product not found with ID: " + order.getProductId());
        }
        
        Order savedOrder = orderRepository.save(order);
        
        // Track order for monitoring
        orderMonitoringService.trackOrder(savedOrder);
        
        return savedOrder;
    }
    
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
    
    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }
    
    public List<Order> getOrdersByProduct(Long productId) {
        return orderRepository.findByProductId(productId);
    }
}
