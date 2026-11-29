package com.railway;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PassengerTest {

    @Nested
    class AgeBoundaryTests {

        @ParameterizedTest
        @ValueSource(ints = {-1, 121})
        void shouldRejectInvalidAge(int age) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Passenger(age, PassengerType.ADULT, false));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 1, 119, 120})
        void shouldAcceptValidAge(int age) {
            Passenger passenger =
                    new Passenger(age, PassengerType.ADULT, false);

            assertEquals(age, passenger.getAge());
        }
    }

    @Nested
    class ChildBoundaryTests {

        @ParameterizedTest
        @ValueSource(ints = {12, 13})
        void shouldAcceptEligibleChild(int age) {
            Passenger passenger =
                    new Passenger(age, PassengerType.CHILD, false);

            assertEquals(PassengerType.CHILD, passenger.getType());
        }

        @ParameterizedTest
        @ValueSource(ints = {14, 15})
        void shouldRejectIneligibleChild(int age) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Passenger(age, PassengerType.CHILD, false));
        }
    }

    @Nested
    class StudentBoundaryTests {

        @ParameterizedTest
        @ValueSource(ints = {14, 15, 25, 26})
        void shouldAcceptEligibleStudent(int age) {
            Passenger passenger =
                    new Passenger(age, PassengerType.STUDENT, true);

            assertEquals(PassengerType.STUDENT, passenger.getType());
        }

        @ParameterizedTest
        @ValueSource(ints = {13, 27})
        void shouldRejectIneligibleStudent(int age) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Passenger(age, PassengerType.STUDENT, true));
        }
    }
}