package com.shop.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(unique = true, nullable = false) private String email;
    private String password;
    private String fullName;
    private String phone;
    private String address;
    @Enumerated(EnumType.STRING) private Role role = Role.CUSTOMER;
    private String provider = "LOCAL";   // LOCAL | GOOGLE
    private boolean enabled = true;
}
