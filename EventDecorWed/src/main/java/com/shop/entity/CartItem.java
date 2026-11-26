package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity @Getter @Setter @NoArgsConstructor
public class CartItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private User user;
    @ManyToOne(optional = false) private EventService service;
    private LocalDate eventDate;
    private int guests;

    public BigDecimal getSubtotal() { return service.priceFor(guests); }
}
