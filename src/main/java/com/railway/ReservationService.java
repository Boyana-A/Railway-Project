package com.railway;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class ReservationService {
    private final RailwayService railwayService;
    private final Map<String, Booking> reservations = new LinkedHashMap<>();

    public ReservationService(RailwayService railwayService) {
        this.railwayService = Objects.requireNonNull(railwayService);
    }

    public Booking createReservation(Train train, TicketType type, int age,
                                     Railcard card, boolean travellingWithChild) {
        Booking booking = railwayService.bookTicket(train, type, age, card, travellingWithChild);
        reservations.put(booking.getReference(), booking);
        return booking;
    }

    public Booking viewReservation(String reference){
        Booking booking = reservations.get(reference);
        if(booking == null){
            throw new IllegalArgumentException("Reservation not found: " + reference);
        }
        return booking;
    }
}