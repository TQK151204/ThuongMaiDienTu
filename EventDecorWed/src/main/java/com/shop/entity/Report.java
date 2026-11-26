package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Getter @Setter @NoArgsConstructor
public class Report {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne private User reporter;
    private String targetType;   // PRODUCT | SHOP
    private Long targetId;
    private String targetName;
    @Column(length = 1000) private String reason;
    private String status = "OPEN";   // OPEN | RESOLVED
    private String adminNote;
    private LocalDateTime createdAt = LocalDateTime.now();
}
