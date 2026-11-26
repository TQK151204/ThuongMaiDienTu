package com.shop.repository;

import com.shop.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CustomPackageRepo extends JpaRepository<CustomPackageRequest, Long> {
    List<CustomPackageRequest> findByShopOrderByCreatedAtDesc(Shop shop);
    List<CustomPackageRequest> findByCustomerOrderByCreatedAtDesc(User customer);
    List<CustomPackageRequest> findByCustomerOrCustomerEmailIgnoreCaseOrderByCreatedAtDesc(User customer, String email);
    List<CustomPackageRequest> findAllByOrderByCreatedAtDesc();
}