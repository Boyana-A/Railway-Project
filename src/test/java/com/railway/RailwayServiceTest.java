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

    private Train createTrain(int hour, int minute) {
        return new Train(
                "t101",
                "plovdiv",
                LocalTime.of(hour, minute),
                150
        );
    }

    @BeforeEach
    void setUp() {
        service = RailwayService.sampleData();
    }

    @Nested
    class SearchTrainsTests {
        @Nested
        class InputValidationTests {
            @Test
            void shouldRejectNullDestination() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.searchTrains(null, LocalTime.of(9, 30))
                );
            }

            @Test
            void shouldRejectNullDepartureTime() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.searchTrains("Plovdiv", null)
                );
            }

            @Test
            void shouldRejectBlankDestination() {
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
            void shouldReturnMatchingTrainsAfterEarliestTime() {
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
            void shouldNotReturnMatchingTrainsWhenDestinationDoesNotExist() {
                // Given
                String destination = "BlahBlah";
                LocalTime earliestTime = LocalTime.of(9, 30);

                // When
                List<Train> matches = service.searchTrains(destination, earliestTime);

                // Then
                assertTrue(matches.isEmpty());
            }

            @Test
            void shouldNotReturnMatchingTrainsWhenThereAreNoAvailableTrains() {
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
            void shouldRejectNullTrain() {
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(null, ONE_WAY, 33, NONE, false)
                );
            }

            @Test
            void shouldRejectNullType() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, null, 33, NONE, false)
                );
            }

            @Test
            void shouldRejectNullCard() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 33, null, false)
                );
            }

            @Test
            void shouldRejectAgeLesThan0() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, -5, NONE, false)
                );
            }

            @Test
            void shouldRejectAgeAbove120() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 121, NONE, false)
                );
            }

            @Test
            void shouldAcceptMaximumAgeOf120() {
                // Given
                Train train = createTrain(8, 30);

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
            void shouldRejectOver60CardWhenUserIsBelow60() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, 59, OVER_60, false)
                );
            }

            @Test
            void shouldApplySeniorRailcardDiscount() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertDoesNotThrow(() -> {
                    service.calculatePrice(train, ONE_WAY, 60, OVER_60, false);
                });
            }

            @Test
            void shouldDoubleThePriceForRoundTrip() {
                // Given
                Train train = createTrain(8, 30);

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
            void shouldApplySaverDiscountDuringOffPeakHours() {
                // Given
                Train train = createTrain(9, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 30, NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("28.50"), calculatedPrice);
            }

            @Test
            void shouldNotLowerPriceDuringRushHours() {
                // Given
                Train train = createTrain(16, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 30, NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("30.00"), calculatedPrice);
            }

            @Test
            void shouldApplyDiscountDuringSaverEvening() {
                // Given
                Train train = createTrain(19, 31);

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
            void shouldApplySeniorRailcardDiscount() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 65, OVER_60, false)
                );

                //Then
                assertEquals(new BigDecimal("19.80"), calculatedPrice);
            }

            @Test
            void shouldApplyFamilyDiscountWhenTravellingWithChild() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 40, FAMILY, true)
                );

                //Then
                assertEquals(new BigDecimal("15.00"), calculatedPrice);
            }

            @Test
            void shouldNotApplyFamilyDiscountWhenTravellingWithChild() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, 40, FAMILY, false)
                );

                //Then
                assertEquals(new BigDecimal("30.00"), calculatedPrice);
            }

            @Test
            void shouldApplyChildDiscountWithoutFamilyCard() {
                // Given
                Train train = createTrain(8, 30);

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
        void shouldRejectWhenTrainIsNull() {
            assertThrows(IllegalArgumentException.class, () ->
                    service.bookTicket(null, ONE_WAY, 40, NONE, false));
        }

        @Test
        void shouldAcceptWhenTrainExists() {
            // Given
            Train train = createTrain(8, 30);

            // When & Then
            assertDoesNotThrow(() -> {
                service.bookTicket(train, ONE_WAY, 40, NONE, false);
            });
        }
    }
}
