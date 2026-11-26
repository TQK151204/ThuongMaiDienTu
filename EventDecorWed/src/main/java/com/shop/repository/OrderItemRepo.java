package com.shop.repository;

import com.shop.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface OrderItemRepo extends JpaRepository<OrderItem, Long> {

    /** Số lượt đã đặt của dịch vụ trong một ngày (không tính đơn đã hủy) */
    @Query("select count(i) from OrderItem i where i.service = :s and i.eventDate = :d "
         + "and i.booking.status <> com.shop.entity.OrderStatus.CANCELLED")
    long countBooked(@Param("s") EventService s, @Param("d") LocalDate d);

    /** Các ngày sắp tới đã kín lịch */
    @Query("select i.eventDate from OrderItem i where i.service = :s and i.eventDate > :from "
         + "and i.booking.status <> com.shop.entity.OrderStatus.CANCELLED "
         + "group by i.eventDate having count(i) >= :max order by i.eventDate")
    List<LocalDate> fullDates(@Param("s") EventService s, @Param("from") LocalDate from, @Param("max") long max);
    
    /** Top dịch vụ được đặt nhiều nhất (không tính đơn đã hủy) */
    @Query("""
        select i.service from OrderItem i
        where i.booking.status <> com.shop.entity.OrderStatus.CANCELLED
          and i.service.active = true and i.service.shop.active = true
        group by i.service
        order by count(i) desc
        """)
    List<EventService> findBestSellers(Pageable pageable);
}
