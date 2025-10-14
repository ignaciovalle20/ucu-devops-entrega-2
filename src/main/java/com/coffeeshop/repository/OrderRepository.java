package com.coffeeshop.repository;

import com.coffeeshop.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    List<Order> findByProductId(Long productId);
    
    @Query("SELECT o FROM Order o WHERE o.productId = :productId AND o.orderTime >= :since")
    List<Order> findByProductIdAndOrderTimeAfter(@Param("productId") Long productId, 
                                                @Param("since") LocalDateTime since);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.productId = :productId AND o.orderTime >= :since")
    Long countByProductIdAndOrderTimeAfter(@Param("productId") Long productId, 
                                         @Param("since") LocalDateTime since);
}
