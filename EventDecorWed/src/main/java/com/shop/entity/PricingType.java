package com.shop.entity;

import java.math.BigDecimal;

public enum PricingType {
    FIXED("Trọn gói", ""), PER_GUEST("Theo khách", " / khách"), PER_TABLE("Theo bàn (10 khách)", " / bàn");
    private final String label; private final String unit;
    PricingType(String label, String unit) { this.label = label; this.unit = unit; }
    public String getLabel() { return label; }
    public String getUnit() { return unit; }

    public BigDecimal calc(BigDecimal price, int guests) {
        return switch (this) {
            case FIXED -> price;
            case PER_GUEST -> price.multiply(BigDecimal.valueOf(guests));
            case PER_TABLE -> price.multiply(BigDecimal.valueOf((guests + 9) / 10));
        };
    }
}
