package com.shop.repository;

import com.shop.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepo extends JpaRepository<Order, Long> {
    List<Order> findByCustomerOrderByCreatedAtDesc(User customer);
    List<Order> findByShopOrderByCreatedAtDesc(Shop shop);
    List<Order> findAllByOrderByCreatedAtDesc();
}
