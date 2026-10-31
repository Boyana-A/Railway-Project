package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static com.railway.Railcard.*;
import static com.railway.TicketType.ONE_WAY;
import static com.railway.TicketType.ROUND_TRIP;
import static org.junit.jupiter.api.Assertions.*;

class RailwayServiceTest {

    private RailwayService service;

    @BeforeEach
    void setUp() {
        service = RailwayService.sampleData();
    }

    @Nested
    class SearchTrainsTests {
        @Nested
        class InputValidationTests {
            @Test
            void shouldThrowExceptionWhenDestinationIsNull() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.searchTrains(null, LocalTime.of(9, 30))
                );
            }

            @Test
            void shouldThrowExceptionWhenTimeIsBlank() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.searchTrains("Plovdiv", null)
                );
            }

            @Test
            void shouldThrowExceptionWhenDestinationIsBlank() {
                // Given
                String destination = "   ";
                LocalTime earliestTime = LocalTime.of(9, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.searchTrains(destination, earliestTime)
                );
            }
        }

        @Nested
        class SearchResultsTests {
            @Test
            void shouldAddTrainMatchesWhenDestinationExistsAndTrainIsAfterTheTime() {
                // Given
                String destination = "Plovdiv";
                LocalTime earliestTime = LocalTime.of(9, 30);

                // When
                List<Train> matches = service.searchTrains(destination, earliestTime);

                // Then
                assertEquals(2, matches.size());
                assertTrue(matches.stream().allMatch(train -> train.getDestination().equalsIgnoreCase(destination)
                        && !train.getDeparture().isBefore(earliestTime)));
            }

            @Test
            void shouldNotAddTrainMatchesWhenDestinationDoesNotExist() {
                // Given
                String destination = "BlahBlah";
                LocalTime earliestTime = LocalTime.of(9, 30);

                // When
                List<Train> matches = service.searchTrains(destination, earliestTime);

                // Then
                assertTrue(matches.isEmpty());
            }

            @Test
            void shouldNotAddTrainMatchesWhenThereAreNoAvailableTrains() {
                // Given
                String destination = "Plovdiv";
                LocalTime earliestTime = LocalTime.of(22, 30);

                // When
                List<Train> matches = service.searchTrains(destination, earliestTime);

                // Then
                assertTrue(matches.isEmpty());
            }
        }
    }

    @Nested
    class CalculatePriceTests {
        @Nested
        class InputValidationTests {
            @Test
            void shouldThrowExceptionWhenTrainIsNull() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(null, ONE_WAY, 33, NONE, false)
                );
            }

            @Test
            void shouldThrowExceptionWhenTypeIsNull() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, null, 33, NONE, false)
                );
            }

            @Test
            void shouldThrowExceptionWhenCardIsNull() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 33, null, false)
                );
            }

            @Test
            void shouldThrowExceptionWhenAgeIsLessThanZero() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, -5, NONE, false)
                );
            }

            @Test
            void shouldThrowExceptionWhenAgeIsOverThan120() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 121, NONE, false)
                );
            }

            @Test
            void shouldNotThrowExceptionWhenAgeIs120() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 120, NONE, false)
                );

                // Then
                assertEquals(0, calculatedPrice.compareTo(new BigDecimal("30.00")));
            }
        }

        @Nested
        class TicketTypeTests {
            @Test
            void shouldThrowExceptionWhenOver60CardIsSelectedAndUserIsBelow60() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 59, OVER_60, false)
                );
            }

            @Test
            void shouldNotThrowExceptionWhenOver60CardIsSelectedAndUserIs60() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When & Then
                assertDoesNotThrow(() -> {
                    service.calculatePrice(train, ONE_WAY, 60, OVER_60, false);
                });
            }

            @Test
            void shouldDoubleThePriceWhenItIsARoundTrip() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ROUND_TRIP, 30, NONE, false)
                );

                // Then
                assertEquals(0, calculatedPrice.compareTo(new BigDecimal("60.00")));
            }
        }

        @Nested
        class TimeBasedPricingTests {
            @Test
            void shouldLowerPriceDuringSaverTimes() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(9, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 30, NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("28.50"), calculatedPrice);
            }

            @Test
            void shouldNotLowerPriceDuringRushHour() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(16, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 30, NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("30.00"), calculatedPrice);
            }

            @Test
            void shouldLowerPriceDuringSaverEvening() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(19, 31), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 30, NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("28.50"), calculatedPrice);
            }
        }

        @Nested
        class RailcardDiscountTests {
            @Test
            void shouldLowerPricesForUsersOver60() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 65, OVER_60, false)
                );

                //Then
                assertEquals(new BigDecimal("19.80"), calculatedPrice);
            }

            @Test
            void shouldLowerPricesForFamilyWithChild() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 40, FAMILY, true)
                );

                //Then
                assertEquals(new BigDecimal("15.00"), calculatedPrice);
            }

            @Test
            void shouldNotLowerPricesForFamilyWithoutAChild() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 40, FAMILY, false)
                );

                //Then
                assertEquals(new BigDecimal("30.00"), calculatedPrice);
            }

            @Test
            void shouldLowerPricesForNotSelectingFamilyWhileHavingAChild() {
                // Given
                Train train = new Train(
                        "T101", "Plovdiv", LocalTime.of(8, 30), 150
                );

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 40, NONE, true)
                );

                //Then
                assertEquals(new BigDecimal("27.00"), calculatedPrice);
            }
        }
    }

    @Nested
    class BookTicketTests {
        @Test
        void shouldThrowExceptionWhenTrainDoesNotExist() {
            assertThrows(IllegalArgumentException.class, () ->
                    service.bookTicket(null, ONE_WAY, 40, NONE, false));
        }

        @Test
        void shouldNotThrowExceptionWhenTrainExists() {
            // Given
            Train train = new Train(
                    "T101", "Plovdiv", LocalTime.of(8, 30), 150
            );

            // When & Then
            assertDoesNotThrow(() -> {
                service.bookTicket(train, ONE_WAY, 40, NONE, false);
            });
        }
    }
}
