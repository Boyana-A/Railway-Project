package com.railway;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class PromotionService {
    private static final int PRICE_SCALE = 2;
    private final CustomerService customers;
    private final Clock clock;
    private final Set<String> newsletterSubscribers = new HashSet<>();

    public PromotionService(CustomerService customers, Clock clock) {
        this.customers = Objects.requireNonNull(customers, "customers");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public CustomerProfile requireCustomer(String customerId) {
        return customers.viewCustomer(customerId);
    }

    CouponCode parseCouponCode(String code) {
        return CouponCode.parse(code);
    }

    public void setNewsletterSubscribed(String customerId, boolean subscribed) {
        requireCustomer(customerId);
        if (subscribed) {
            newsletterSubscribers.add(customerId);
        } else {
            newsletterSubscribers.remove(customerId);
        }
    }

    public boolean isNewsletterSubscribed(String customerId) {
        requireCustomer(customerId);
        return newsletterSubscribers.contains(customerId);
    }

    public BigDecimal applyCoupon(BigDecimal price, CouponCode code,
                                  String customerId, boolean firstReservation) {
        CustomerProfile customer = requireCustomer(customerId);
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("Invalid ticket price");
        }
        if (code == null) {
            return price;
        }
        switch (code) {
            case WELCOME_10 -> {
                if (!firstReservation) {
                    throw new IllegalArgumentException("WELCOME10 only applies to the first reservation");
                }
            }
            case BIRTHDAY_15 -> {
                LocalDate today = LocalDate.now(clock);
                LocalDate dob = customer.getDateOfBirth();
                if (dob.getMonth() != today.getMonth()
                        || dob.getDayOfMonth() != today.getDayOfMonth()) {
                    throw new IllegalArgumentException("BIRTHDAY15 is only valid on the birthday");
                }
            }
            case NEWS_5 -> {
                if (!newsletterSubscribers.contains(customerId)) {
                    throw new IllegalArgumentException("NEWS5 requires newsletter subscription");
                }
            }
            case RAIL_10, SAVE_5 -> {}
        }
        return reapplyIssuedCoupon(price, code);
    }

    BigDecimal reapplyIssuedCoupon(BigDecimal price, CouponCode code) {
        Objects.requireNonNull(price, "price");
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Invalid ticket price");
        }
        return code == null ? price : price.multiply(code.getMultiplier())
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }
}
