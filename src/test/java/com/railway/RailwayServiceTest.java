package com.railway;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

    private Passenger createAdultPassenger(int age) {
        return new Passenger(age, PassengerType.ADULT, false);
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
                        service.calculatePrice(null, ONE_WAY, createAdultPassenger(30), NONE, false)
                );
            }

            @Test
            void shouldRejectNullType() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, null, createAdultPassenger(30), NONE, false)
                );
            }

            @Test
            void shouldRejectNullCard() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(30), null, false)
                );
            }

            @Test
            void shouldRejectNullPassenger() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, null, NONE, false)
                );
            }

            @Test
            void shouldRejectAgeLesThan0() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(-5), NONE, false)
                );
            }

            @Test
            void shouldRejectAgeAbove120() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(121), NONE, false)
                );
            }

            @Test
            void shouldAcceptMaximumAgeOf120() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(120), NONE, false)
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
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(59), OVER_60, false)
                );
            }

            @Test
            void shouldApplySeniorRailcardDiscount() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertDoesNotThrow(() -> {
                    service.calculatePrice(train, ONE_WAY, createAdultPassenger(60), OVER_60, false);
                });
            }

            @Test
            void shouldDoubleThePriceForRoundTrip() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ROUND_TRIP, createAdultPassenger(30), NONE, false)
                );

                // Then
                assertEquals(0, calculatedPrice.compareTo(new BigDecimal("60.00")));
            }
        }

        @Nested
        class TimeBasedPricingTests {
            @ParameterizedTest
            @CsvSource({
                    "08:30, 30.00",
                    "09:29, 30.00",
                    "09:30, 28.50",
                    "15:59, 28.50",
                    "16:00, 30.00",
                    "19:29, 30.00",
                    "19:30, 28.50",
                    "20:00, 28.50",
                    "09:31, 28.50",
                    "16:01, 30.00",
                    "19:31, 28.50",
            })
            void shouldCalculateCorrectPriceBasedOnDepartureTime(
                    String departureTime, String expectedPrice) {

                // Given
                LocalTime time = LocalTime.parse(departureTime);
                Train train = createTrain(
                        time.getHour(), time.getMinute()
                );

                // When
                BigDecimal calculatedPrice = service.calculatePrice(
                        train, ONE_WAY, createAdultPassenger(30), NONE, false
                );

                // Then
                assertEquals(
                        new BigDecimal(expectedPrice),
                        calculatedPrice
                );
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
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(65), OVER_60, false)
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
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(40), FAMILY, true)
                );

                //Then
                assertEquals(new BigDecimal("15.00"), calculatedPrice);
            }

            @Test
            void shouldNotApplyFamilyDiscountWithoutChild() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(40), FAMILY, false)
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
                        service.calculatePrice(train, ONE_WAY, createAdultPassenger(40), NONE, true)
                );

                //Then
                assertEquals(new BigDecimal("27.00"), calculatedPrice);
            }
        }

        @Nested
        class passengerConcessionTests {
            @ParameterizedTest
            @CsvSource({
                    "ADULT, 30, false, 30.00",
                    "CHILD, 10, false, 15.00",
                    "STUDENT, 18, true, 15.00",
                    "DISABILITY_ELIGIBLE, 30, true, 15.00"
            })
            void shouldApplyConcessionForEachPassengerType(
                    PassengerType passengerType, int age, boolean concessionVerified,
                    String expectedPrice) {
                Train train = createTrain(8, 30);
                Passenger passenger = new Passenger(age, passengerType, concessionVerified);

                BigDecimal calculatedPrice = service.calculatePrice(
                        train, ONE_WAY, passenger, NONE, false);

                assertEquals(new BigDecimal(expectedPrice), calculatedPrice);
            }

            @Test
            void shouldApplyChildDiscountForPassengerUnder14() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, new Passenger(10, PassengerType.CHILD, false), NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("15.00"), calculatedPrice);
            }

            @Test
            void shouldNotApplyChildDiscountForPassenger14OrOlder() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, new Passenger(14, PassengerType.ADULT, false), NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("30.00"), calculatedPrice);
            }

            @Test
            void shouldApplyStudentDiscountforStudents() {
                // Given
                Train train = createTrain(8, 30);

                // When
                BigDecimal calculatedPrice = assertDoesNotThrow(() ->
                        service.calculatePrice(train, ONE_WAY, new Passenger(18, PassengerType.STUDENT, true), NONE, false)
                );

                //Then
                assertEquals(new BigDecimal("15.00"), calculatedPrice);
            }

            @Test
            void shouldRejectStudentDiscountforNonStudents() {
                // Given
                Train train = createTrain(8, 30);

                // When & Then
                assertThrows(IllegalArgumentException.class, () ->
                        service.calculatePrice(train, ONE_WAY, new Passenger(18, PassengerType.STUDENT, false), NONE, false)
                );
            }
        }

        @Test
        void shouldReturnListOfTrains() {
            // Given
            List<String> expectedTrainIds = List.of("T101", "T102", "T103", "T201", "T202", "T301");

            // When
            List<Train> trains = service.getTrains();

            // Then
            assertEquals(expectedTrainIds, trains.stream().map(Train::getId).toList());
            assertThrows(UnsupportedOperationException.class, trains::clear);
        }
    }
}