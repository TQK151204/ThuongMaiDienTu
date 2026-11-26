package com.shop.entity;

public enum OrderStatus {
    PENDING("Chờ xác nhận"), CONFIRMED("Đã xác nhận"), PREPARING("Đang chuẩn bị"), DONE("Đã hoàn thành"), CANCELLED("Đã hủy");
    private final String label;
    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
