package com.coffeeshop.repository;

import com.coffeeshop.model.Order;
import com.coffeeshop.model.Order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    long countByStatus(OrderStatus status);
}
