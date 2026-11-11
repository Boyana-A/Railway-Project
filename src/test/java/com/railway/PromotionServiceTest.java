package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.railway.CouponCode.BIRTHDAY_15;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.railway.CouponCode.WELCOME_10;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class PromotionServiceTest {
    private static final LocalDate TODAY = LocalDate.of(1990, 1, 15);
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2025-01-15T12:00:00Z"), ZoneOffset.UTC);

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

    @Nested
    class NewsletterTests {
        @Test
        void shouldSetCustomerIdToSubscribed() {
            assertDoesNotThrow(() -> promotionService.setNewsletterSubscribed(customer.getId(), true));

            assertTrue(promotionService.isNewsletterSubscribed(customer.getId()));
        }

        @Test
        void shouldRemoveCustomerIdFromSubscribed() {
            promotionService.setNewsletterSubscribed(customer.getId(), true);

            assertDoesNotThrow(() -> promotionService.setNewsletterSubscribed(customer.getId(), false));

            assertFalse(promotionService.isNewsletterSubscribed(customer.getId()));
        }
    }

    @Nested
    class ApplyCouponTests {
        @Nested
        class ValidationTests {
            @Test
            void shouldRejectWhenPriceIsNull() {
                assertThrows(IllegalArgumentException.class,
                        () -> promotionService.applyCoupon(null, WELCOME_10, customer.getId(), true));
            }

            @Test
            void shouldRejectWhenPriceIsLessThanZero() {
                assertThrows(IllegalArgumentException.class, () -> promotionService.applyCoupon(
                        new BigDecimal("-0.01"), WELCOME_10, customer.getId(), true));
            }

            @Test
            void shouldAcceptWhenPriceIsZero() {
                assertDoesNotThrow(
                        () -> promotionService.applyCoupon(new BigDecimal("5.00"), WELCOME_10, customer.getId(), true));
            }

            @Test
            void shouldKeepTheSamePriceWhenThereIsNoCode() {
                // Given
                BigDecimal startingPrice = new BigDecimal("20.00");

                // When
                BigDecimal finalPrice = promotionService.applyCoupon(
                        startingPrice, null, customer.getId(), true);

                // Then
                assertEquals(startingPrice, finalPrice);
            }
        }

        @Nested
        class CouponCodeTests {
            @Nested
            class WelcomeCodeTests {
                @Test
                void shouldRejectWelcomeCouponIfNotFirstReservation() {
                    assertThrows(IllegalArgumentException.class, () -> promotionService
                            .applyCoupon(new BigDecimal("20.00"), WELCOME_10, customer.getId(), false));
                }

                @Test
                void shouldApplyWelcomeCouponForFirstReservation() {
                    // Given
                    BigDecimal startingPrice = new BigDecimal("20.00");
                    BigDecimal expectedPrice = new BigDecimal("18.00");

                    // When
                    BigDecimal finalPrice = promotionService.applyCoupon(
                            startingPrice, WELCOME_10, customer.getId(), true);

                    // Then
                    assertEquals(expectedPrice, finalPrice);
                }
            }

            @Nested
            class BirthdayCouponTests {

                private CustomerService customerService;
                private PromotionService promotionService;

                @BeforeEach
                void setUp() {
                    customerService = new CustomerService();

                    // Pretend today is June 15, 2026
                    Clock fixedClock = Clock.fixed(
                            Instant.parse("2026-06-15T12:00:00Z"),
                            ZoneOffset.UTC);

                    promotionService = new PromotionService(
                            customerService, fixedClock);
                }

                @Test
                void shouldApplyBirthdayCouponOnBirthday() {
                    // Given
                    CustomerProfile customer = customerService.addCustomer(
                            "Maria", "Ivanova", "maria@example.com",
                            "0888123456", LocalDate.of(2000, 6, 15));
                    BigDecimal startingPrice = new BigDecimal("20.00");

                    // When
                    BigDecimal finalPrice = promotionService.applyCoupon(
                            startingPrice, BIRTHDAY_15,
                            customer.getId(), false);

                    // Then
                    assertEquals(new BigDecimal("17.00"), finalPrice);
                }

                @Test
                void shouldRejectBirthdayCouponWhenMonthIsDifferent() {
                    // Given
                    CustomerProfile customer = customerService.addCustomer(
                            "Maria", "Ivanova", "maria@example.com",
                            "0888123456", LocalDate.of(2000, 7, 15));

                    // When & Then
                    assertThrows(IllegalArgumentException.class, () -> promotionService.applyCoupon(
                            new BigDecimal("20.00"),
                            BIRTHDAY_15,
                            customer.getId(),
                            false));
                }

                @Test
                void shouldRejectBirthdayCouponWhenDayIsDifferent() {
                    // Given
                    CustomerProfile customer = customerService.addCustomer(
                            "Maria", "Ivanova", "maria@example.com",
                            "0888123456", LocalDate.of(2000, 6, 16));

                    // When & Then
                    assertThrows(IllegalArgumentException.class, () -> promotionService.applyCoupon(
                            new BigDecimal("20.00"),
                            BIRTHDAY_15,
                            customer.getId(),
                            false));
                }
            }
        }
    }
}
