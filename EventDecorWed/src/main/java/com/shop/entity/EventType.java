package com.shop.entity;

public enum EventType {
    WEDDING("Tiệc cưới"), ENGAGEMENT("Ăn hỏi / Đính hôn"), BIRTHDAY("Sinh nhật / Thôi nôi"),
    CORPORATE("Sự kiện doanh nghiệp"), PARTY("Tiệc khác");
    private final String label;
    EventType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
