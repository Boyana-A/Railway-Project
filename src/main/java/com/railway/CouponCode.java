package com.railway;

import java.math.BigDecimal;
import java.util.Locale;

public enum CouponCode {
    WELCOME_10("0.90"),
    BIRTHDAY_15("0.85"),
    NEWS_5("0.95"),
    RAIL_10("0.90"),
    SAVE_5("0.95");

    private final BigDecimal multiplier;

    CouponCode(String multiplier) {
        this.multiplier = new BigDecimal(multiplier);
    }

    public BigDecimal getMultiplier() {
        return multiplier;
    }

    public static CouponCode parse(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        try {
            return CouponCode.valueOf(input.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown coupon code: " + input, ex);
        }
    }
}
