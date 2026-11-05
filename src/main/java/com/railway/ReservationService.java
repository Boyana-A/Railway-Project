package com.railway;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;

public class ReservationService {
    private final RailwayService railwayService;
    private final PromotionService promotionService;
    private final Map<String, Booking> reservations = new LinkedHashMap<>();
    private final Map<String, String> reservationCustomerIds = new LinkedHashMap<>();
    private final Map<String, Passenger> reservationPassengers = new LinkedHashMap<>();
    private final Map<String, CouponCode> reservationCoupons = new LinkedHashMap<>();

    public ReservationService(RailwayService railwayService) {
        this(railwayService, null);
    }

    public ReservationService(RailwayService railwayService, PromotionService promotionService) {
        this.railwayService = Objects.requireNonNull(railwayService, "railwayService");
        this.promotionService = promotionService;
    }

    public Booking createReservation(Train train, TicketType type, int age,
                                     Railcard card, boolean travellingWithChild) {
        Booking booking = railwayService.bookTicket(train, type, age, card, travellingWithChild);
        reservations.put(booking.getReference(), booking);
        return booking;
    }

    public Booking createReservationForCustomer(String customerId, Train train, TicketType type,
                                                Passenger passenger, Railcard card,
                                                boolean travellingWithChild, String couponCode) {
        if (promotionService == null) {
            throw new IllegalStateException("A PromotionService is required for customer coupons");
        }
        promotionService.requireCustomer(customerId);
        CouponCode coupon = CouponCode.parse(couponCode);
        Booking basicBooking = railwayService.bookTicket(train, type, passenger, card, travellingWithChild);
        boolean firstBooking = !reservationCustomerIds.containsValue(customerId);
        BigDecimal finalPrice = promotionService.applyCoupon(
                basicBooking.getPrice(), coupon, customerId, firstBooking);
        Booking completed = new Booking(basicBooking.getReference(), train, type,
                finalPrice, BookingStatus.ACTIVE);

        reservations.put(completed.getReference(), completed);
        reservationCustomerIds.put(completed.getReference(), customerId);
        reservationPassengers.put(completed.getReference(), passenger);
        if (coupon != null) {
            reservationCoupons.put(completed.getReference(), coupon);
        }
        return completed;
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

    public List<Booking> viewReservationsForCustomer(String customerId) {
        if (promotionService == null) {
            throw new IllegalStateException("A PromotionService is required for customer reservations");
        }
        promotionService.requireCustomer(customerId);
        List<Booking> results = new ArrayList<>();
        for (Booking booking : reservations.values()) {
            if (customerId.equals(reservationCustomerIds.get(booking.getReference()))) {
                results.add(booking);
            }
        }
        return List.copyOf(results);
    }

    public Passenger viewPassenger(String reference) {
        viewReservation(reference);
        Passenger passenger = reservationPassengers.get(reference);
        if (passenger == null) {
            throw new IllegalArgumentException("No passenger type stored for this reservation");
        }
        return passenger;
    }

    public CouponCode viewCoupon(String reference) {
        viewReservation(reference);
        return reservationCoupons.get(reference); // null means no coupon.
    }

    public Booking editReservation(String reference, Train newTrain, TicketType newType,
                                   int age, Railcard card, boolean travellingWithChild) {
        Booking oldBooking = requireActiveReservation(reference);
        Passenger oldPassenger = reservationPassengers.get(reference);
        if (oldPassenger == null) {
            BigDecimal newPrice = railwayService.calculatePrice(
                    newTrain, newType, age, card, travellingWithChild);
            Booking updated = new Booking(reference, newTrain, newType, newPrice, BookingStatus.ACTIVE);
            reservations.put(reference, updated);
            return updated;
        }
        Passenger newPassenger = new Passenger(age, oldPassenger.getType(),
                oldPassenger.isConcessionVerified());
        return editPromotionalReservation(reference, newTrain, newType,
                newPassenger, card, travellingWithChild);
    }

    public Booking editPromotionalReservation(String reference, Train newTrain, TicketType newType,
                                              Passenger newPassenger, Railcard card,
                                              boolean travellingWithChild) {
        requireActiveReservation(reference);
        if (!reservationPassengers.containsKey(reference)) {
            throw new IllegalArgumentException("Not a customer-linked reservation");
        }
        BigDecimal price = railwayService.calculatePrice(
                newTrain, newType, newPassenger, card, travellingWithChild);
        price = promotionService.reapplyIssuedCoupon(price, reservationCoupons.get(reference));
        Booking edited = new Booking(reference, newTrain, newType, price, BookingStatus.ACTIVE);
        reservations.put(reference, edited);
        reservationPassengers.put(reference, newPassenger);
        return edited;
    }

    public Booking cancelReservation(String reference) {
        Booking oldBooking = requireActiveReservation(reference);
        Booking cancelled = new Booking(oldBooking.getReference(), oldBooking.getTrain(),
                oldBooking.getTicketType(), oldBooking.getPrice(), BookingStatus.CANCELLED);
        reservations.put(reference, cancelled);
        return cancelled;
    }

    private Booking requireActiveReservation(String reference) {
        Booking booking = viewReservation(reference);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Reservation is already cancelled");
        }
        return booking;
    }
}
