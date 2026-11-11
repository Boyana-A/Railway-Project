package com.railway;

import org.junit.jupiter.api.BeforeEach;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class PromotionServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 11);
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2025-01-15T12:00:00Z"), ZoneOffset.UTC);

    private PromotionService promotionService;
    private CustomerService customerService;
    private CustomerProfile customer;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService();
        promotionService = new PromotionService(customerService, FIXED_CLOCK);
        customer = addCustomer(TODAY);
    }

    private CustomerProfile addCustomer(LocalDate dateOfBirth) {
        return customerService.addCustomer(
                "Jane", "Doe", "jane.doe@example.com", "1234567890", dateOfBirth);
    }
}
