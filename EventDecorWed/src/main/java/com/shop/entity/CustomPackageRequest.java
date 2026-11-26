package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class CustomPackageRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Shop shop;

    @ManyToOne
    private User customer; // Có giá trị nếu khách đã đăng nhập

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String customerEmail;

    @Column(nullable = false)
    private String customerPhone;

    @Column(length = 1000)
    private String selectedServices; // Các mục dịch vụ khách chọn

    @Column(length = 2000)
    private String description;      // Mô tả yêu cầu chi tiết

    private LocalDate eventDate;
    private Integer guests;

    private BigDecimal quotedPrice;  // Giá đối tác báo lại sau khi tư vấn
    @Column(length = 1000)
    private String sellerNote;       // Ghi chú tư vấn của đối tác

    private String status = "NEW";   // NEW | CONSULTED | QUOTED | PAID | CANCELLED
    private LocalDateTime createdAt = LocalDateTime.now();
}