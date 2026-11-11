package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static com.railway.CouponCode.BIRTHDAY_15;
import static com.railway.CouponCode.NEWS_5;
import static com.railway.CouponCode.RAIL_10;
import static com.railway.CouponCode.SAVE_5;
import static com.railway.CouponCode.WELCOME_10;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                BigDecimal finalPrice = promotionService.applyCoupon(
                        new BigDecimal("0.00"), WELCOME_10, customer.getId(), true);

                assertEquals(new BigDecimal("0.00"), finalPrice);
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
            @ParameterizedTest
            @CsvSource({
                    "RAIL_10, 18.00",
                    "SAVE_5, 19.00"
            })
            void shouldApplyCouponsWithoutAdditionalEligibility(
                    CouponCode code, String expectedPrice) {
                BigDecimal finalPrice = promotionService.applyCoupon(
                        new BigDecimal("20.00"), code, customer.getId(), false);

                assertEquals(new BigDecimal(expectedPrice), finalPrice);
            }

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

            @Nested
            class NewsletterCouponTests {
                @Test
                void shouldRejectIfCustomerIsNotSubscribedToNewsletter() {
                    // Given
                    CustomerProfile customer = customerService.addCustomer(
                            "Maria", "Ivanova", "maria@example.com",
                            "0888123456", LocalDate.of(2000, 6, 16));

                    String id = customer.getId();

                    assertThrows(IllegalArgumentException.class, () -> promotionService.applyCoupon(new BigDecimal("20.00"),
                            NEWS_5,
                            id,
                            false));
                }

                @Test
                void shouldApplyNewsletterCouponWhenCustomerIsSubscribed() {
                    promotionService.setNewsletterSubscribed(customer.getId(), true);

                    BigDecimal finalPrice = promotionService.applyCoupon(
                            new BigDecimal("20.00"), NEWS_5, customer.getId(), false);

                    assertEquals(new BigDecimal("19.00"), finalPrice);
                }
            }
        }
    }

    @Nested
    class ReapplyIssuedCouponTests {
        @Test
        void shouldReturnOriginalPriceWhenNoCouponWasIssued() {
            BigDecimal price = new BigDecimal("20.00");

            BigDecimal result = promotionService.reapplyIssuedCoupon(price, null);

            assertEquals(price, result);
        }

        @Test
        void shouldApplyIssuedCouponAndRoundToTwoDecimalPlaces() {
            BigDecimal result = promotionService.reapplyIssuedCoupon(
                    new BigDecimal("20.01"), SAVE_5);

            assertEquals(new BigDecimal("19.01"), result);
        }

        @Test
        void shouldRejectNullPrice() {
            assertThrows(NullPointerException.class,
                    () -> promotionService.reapplyIssuedCoupon(null, SAVE_5));
        }

        @Test
        void shouldRejectNegativePrice() {
            assertThrows(IllegalArgumentException.class,
                    () -> promotionService.reapplyIssuedCoupon(new BigDecimal("-0.01"), SAVE_5));
        }
    }

    @Nested
    class ParseCouponCodeTests {
        @ParameterizedTest
        @CsvSource({
                "WELCOME10, WELCOME_10",
                "BIRTHDAY15, BIRTHDAY_15",
                "NEWS5, NEWS_5",
                "RAIL10, RAIL_10",
                "SAVE5, SAVE_5",
                "  welcome_10  , WELCOME_10"
        })
        void shouldParseSupportedCouponCodes(String input, CouponCode expected) {
            assertEquals(expected, promotionService.parseCouponCode(input));
        }

        @Test
        void shouldReturnNullWhenCouponCodeIsNullOrBlank() {
            assertNull(promotionService.parseCouponCode(null));
            assertNull(promotionService.parseCouponCode("  "));
        }

        @Test
        void shouldRejectUnknownCouponCode() {
            assertThrows(IllegalArgumentException.class,
                    () -> promotionService.parseCouponCode("NOTACODE"));
        }
    }
}
