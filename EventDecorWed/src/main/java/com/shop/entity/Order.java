package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Đơn đặt dịch vụ (mỗi nhà cung cấp một đơn) */
@Entity(name = "ShopOrder") @Table(name = "orders")
@Getter @Setter @NoArgsConstructor
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private User customer;
    @ManyToOne(optional = false) private Shop shop;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal depositAmount = BigDecimal.ZERO;     // đặt cọc 30%
    @Enumerated(EnumType.STRING) private OrderStatus status = OrderStatus.PENDING;
    private String contactName;
    private String phone;
    private String venue;                                    // địa điểm tổ chức
    @Column(length = 1000) private String note;
    private LocalDate eventDate;                             // ngày sớm nhất trong đơn
    private String paymentMethod = "ONLINE";                 // ONLINE | CASH
    private String paymentStatus = "UNPAID";                 // UNPAID | DEPOSIT_PAID | PAID
    private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL) private List<OrderItem> items = new ArrayList<>();

    public BigDecimal getRemaining() { return total.subtract(depositAmount); }
}
