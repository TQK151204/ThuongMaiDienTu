package com.shop.repository;

import com.shop.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface ServiceRepo extends JpaRepository<EventService, Long> {

    @Query("""
        select s from EventService s
        where s.active = true and s.shop.active = true
          and lower(s.name) like lower(concat('%', :q, '%'))
          and lower(coalesce(s.city, '')) like lower(concat('%', :city, '%'))
          and (:type is null or s.eventType = :type)
          and (:cat is null or s.category.id = :cat)
          and (:style is null or s.style.id = :style)
          and (:guests is null or s.capacity = 0 or s.capacity >= :guests)
          and (:min is null or s.price >= :min)
          and (:max is null or s.price <= :max)
        """)
    Page<EventService> search(@Param("q") String q, @Param("city") String city, @Param("type") EventType type,
                              @Param("cat") Long cat, @Param("style") Long style, @Param("guests") Integer guests,
                              @Param("min") BigDecimal min, @Param("max") BigDecimal max, Pageable pageable);

    List<EventService> findByShopAndActiveTrue(Shop shop);
    List<EventService> findByActiveTrue();
}
