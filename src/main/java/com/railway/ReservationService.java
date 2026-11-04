package com.railway;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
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

    public Booking viewReservation(String reference) {
        Booking booking = reservations.get(reference);
        if (booking == null) {
            throw new IllegalArgumentException("Reservation not found: " + reference);
        }
        return booking;
    }

    public List<Booking> viewReservations() {
        return List.copyOf(reservations.values());
    }

    private Booking requireActiveReservation(String reference) {
        Booking booking = viewReservation(reference);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Reservation is already cancelled");
        }
        return booking;
    }

    public Booking modifyReservation(String reference, Train newTrain, TicketType newType,
                                   int age, Railcard card, boolean travellingWithChild) {
        Booking oldBooking = requireActiveReservation(reference);
        BigDecimal newPrice = railwayService.calculatePrice(
                newTrain, newType, age, card, travellingWithChild);
        Booking updated = new Booking(oldBooking.getReference(), newTrain, newType,
                newPrice, BookingStatus.ACTIVE);
        reservations.put(reference, updated);
        return updated;
    }

    public Booking cancelReservation(String reference) {
        Booking oldBooking = requireActiveReservation(reference);
        Booking cancelled = new Booking(oldBooking.getReference(), oldBooking.getTrain(),
                oldBooking.getTicketType(), oldBooking.getPrice(), BookingStatus.CANCELLED);
        reservations.put(reference, cancelled);
        return cancelled;
    }
}