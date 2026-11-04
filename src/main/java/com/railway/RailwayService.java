package com.railway;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RailwayService {
    private static final LocalTime SAVER_START = LocalTime.of(9, 30);
    private static final LocalTime RUSH_START = LocalTime.of(16, 0);
    private static final LocalTime SAVER_EVENING = LocalTime.of(19, 30);
    private static final BigDecimal PRICE_PER_KM = new BigDecimal("0.20"); // demo assumption

    // Constants
    private final static int MIN_AGE = 0;
    private final static int MAX_AGE = 120;
    private final static int SENIOR_AGE = 60;
    private final static BigDecimal SAVER_DISCOUNT = new BigDecimal("0.95");
    private final static BigDecimal SENIOR_DISCOUNT = new BigDecimal("0.66");
    private final static BigDecimal FAMILY_DISCOUNT = new BigDecimal("0.50");
    private final static BigDecimal CHILD_DISCOUNT = new BigDecimal("0.90");

    private static final int ROUND_TRIP_FACTOR = 2;
    private static final int PRICE_SCALE = 2;
    private static final int BOOKING_REFERENCE_LENGTH = 8;

    private final List<Train> trains;

    public RailwayService(List<Train> trains) {
        this.trains = List.copyOf(trains);
    }

    public static RailwayService sampleData() {
        return new RailwayService(List.of(
            new Train("T101", "Plovdiv", LocalTime.of(8, 30), 150),
            new Train("T102", "Plovdiv", LocalTime.of(10, 0), 150),
            new Train("T103", "Plovdiv", LocalTime.of(20, 0), 150),
            new Train("T201", "Varna", LocalTime.of(11, 0), 450),
            new Train("T202", "Varna", LocalTime.of(17, 15), 450),
            new Train("T301", "Burgas", LocalTime.of(14, 30), 380)
        ));
    }

    public List<Train> searchTrains(String destination, LocalTime earliestTime) {
        if (destination == null || destination.isBlank() || earliestTime == null) {
            throw new IllegalArgumentException("Destination and time are required");
        }
        List<Train> matches = new ArrayList<>();
        for (Train train : trains) {
            if (train.getDestination().equalsIgnoreCase(destination.trim())
                    && !train.getDeparture().isBefore(earliestTime)) {
                matches.add(train);
            }
        }
        return matches;
    }

    public BigDecimal calculatePrice(Train train, TicketType type, int age,
                                     Railcard card, boolean travellingWithChild) {
        if (train == null || type == null || card == null || age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException("Invalid pricing input");
        }
        if (card == Railcard.OVER_60 && age < SENIOR_AGE) {
            throw new IllegalArgumentException("Over-60 card requires age 60 or above");
        }
        BigDecimal price = PRICE_PER_KM.multiply(BigDecimal.valueOf(train.getDistanceKm()));
        if (type == TicketType.ROUND_TRIP) {
            price = price.multiply(BigDecimal.valueOf(ROUND_TRIP_FACTOR));
        }
        LocalTime time = train.getDeparture();
        if ((!time.isBefore(SAVER_START) && time.isBefore(RUSH_START))
                || !time.isBefore(SAVER_EVENING)) {
            price = price.multiply(SAVER_DISCOUNT);
        }
        if (card == Railcard.OVER_60) {
            price = price.multiply(SENIOR_DISCOUNT);
        } else if (card == Railcard.FAMILY && travellingWithChild) {
            price = price.multiply(FAMILY_DISCOUNT);
        } else if (travellingWithChild) {
            price = price.multiply(CHILD_DISCOUNT);
        }
        return price.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }

    public Booking bookTicket(Train train, TicketType type, int age,
                              Railcard card, boolean travellingWithChild) {
        if (train == null) {
            throw new IllegalArgumentException("Select a train first");
        }
        BigDecimal price = calculatePrice(train, type, age, card, travellingWithChild);
        String reference = "RB-" + UUID.randomUUID().toString().substring(0, BOOKING_REFERENCE_LENGTH).toUpperCase();
        return new Booking(reference, train, type, price, BookingStatus.ACTIVE);
    }
}
