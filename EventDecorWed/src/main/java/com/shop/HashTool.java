package com.shop;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class HashTool {
    public static void main(String[] args) {
        System.out.println(new BCryptPasswordEncoder().encode("MatKhau@123"));
    }
}