package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RailwayServiceTest {

    private RailwayService service;

    @BeforeEach
    void setUp() {
        service = RailwayService.sampleData();
    }

    @Test
    void shouldThrowExceptionWhenDestinationIsNull() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.searchTrains(null, LocalTime.of(9, 30));
        });
    }

    @Test
    void shouldThrowExceptionWhenTimeIsBlank() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.searchTrains("Plovdiv", null);
        });
    }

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
    void shouldThrowExceptionWhenDestinationIsBlank() {
        // Given
        String destination = "   ";
        LocalTime earliestTime = LocalTime.of(9, 30);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            service.searchTrains(destination, earliestTime);
        });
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
