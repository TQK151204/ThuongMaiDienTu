package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

/** Dịch vụ / gói sự kiện do nhà cung cấp đăng bán */
@Entity @Getter @Setter @NoArgsConstructor
public class EventService {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String name;
    private BigDecimal price = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) private PricingType pricingType = PricingType.FIXED;
    @Enumerated(EnumType.STRING) private EventType eventType = EventType.WEDDING;
    private String city;
    @Column(length = 2000) private String description;
    private String imageUrl;
    private int capacity;      // sức chứa tối đa (khách), 0 = không giới hạn
    private int maxPerDay = 1; // số lượt nhận tối đa mỗi ngày
    private boolean active = true;
    @ManyToOne(optional = false) private Shop shop;
    @ManyToOne private Style style;
    @ManyToOne private Category category;

    public BigDecimal priceFor(int guests) { return pricingType.calc(price, guests); }
}
