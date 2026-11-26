package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;

/** Phong cách tổ chức: Sang trọng, Truyền thống, Garden... */
@Entity @Getter @Setter @NoArgsConstructor
public class Style {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String name;
}
