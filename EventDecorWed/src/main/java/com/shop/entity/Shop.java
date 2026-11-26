package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor
public class Shop {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private String address;
    private String capacity;
    private String taxCode;
    @Column(length = 1000) private String description;
    private String bankName;
    private String bankAccount;
    private String bankAccountHolder;
    private String status = "APPROVED"; // PENDING | APPROVED | REJECTED
    private boolean active = true;
    @OneToOne private User owner;
}