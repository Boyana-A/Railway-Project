package com.railway;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class ReservationService {
    private static final int BOOKING_REFERENCE_LENGTH = 8;

    private final RailwayService railwayService;
    private final PromotionService promotionService;
    private final Map<String, Booking> reservations = new LinkedHashMap<>();
    private final Map<String, String> reservationCustomerIds = new LinkedHashMap<>();
    private final Map<String, Passenger> reservationPassengers = new LinkedHashMap<>();
    private final Map<String, CouponCode> reservationCoupons = new LinkedHashMap<>();
    private final Map<String, Railcard> reservationRailcards = new LinkedHashMap<>();
    private final Map<String, Boolean> reservationChildTravel = new LinkedHashMap<>();

    public ReservationService(RailwayService railwayService) {
        this(railwayService, null);
    }

    public ReservationService(RailwayService railwayService, PromotionService promotionService) {
        this.railwayService = Objects.requireNonNull(railwayService, "railwayService");
        this.promotionService = promotionService;
    }

    public Booking createReservation(String customerId, Train train, TicketType type,
                                     Passenger passenger, Railcard card,
                                     boolean travellingWithChild, String couponCode) {
        CouponCode coupon = null;
        if (couponCode != null && !couponCode.isBlank()) {
            if (promotionService == null) {
                throw new IllegalStateException("A PromotionService is required to validate coupons");
            }
            coupon = promotionService.parseCouponCode(couponCode);
        }
        boolean customerLinked = customerId != null;
        if (customerLinked) {
            if (customerId.isBlank()) {
                throw new IllegalArgumentException("Customer ID cannot be blank");
            }
            if (promotionService == null) {
                throw new IllegalStateException("A PromotionService is required for customer reservations");
            }
            promotionService.requireCustomer(customerId);
        } else if (coupon != null) {
            throw new IllegalArgumentException("A customer is required to use a coupon");
        }

        BigDecimal price = railwayService.calculatePrice(
                train, type, passenger, card, travellingWithChild);
        if (coupon != null) {
            boolean firstReservation = !reservationCustomerIds.containsValue(customerId);
            price = promotionService.applyCoupon(price, coupon, customerId, firstReservation);
        }

        String reference = generateReference();
        Booking booking = new Booking(reference, train, type, price, BookingStatus.ACTIVE);
        reservations.put(reference, booking);
        reservationPassengers.put(reference, passenger);
        reservationRailcards.put(reference, card);
        reservationChildTravel.put(reference, travellingWithChild);
        if (customerLinked) {
            reservationCustomerIds.put(reference, customerId);
        }
        if (coupon != null) {
            reservationCoupons.put(reference, coupon);
        }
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

    public Railcard viewRailcard(String reference) {
        viewReservation(reference);
        return reservationRailcards.get(reference);
    }

    public boolean viewTravellingWithChild(String reference) {
        viewReservation(reference);
        return Boolean.TRUE.equals(reservationChildTravel.get(reference));
    }

    public CouponCode viewCoupon(String reference) {
        viewReservation(reference);
        return reservationCoupons.get(reference); // null means no coupon.
    }

    public Booking editReservation(String reference, Train newTrain, TicketType newType,
                                   Passenger newPassenger, Railcard card,
                                   boolean travellingWithChild) {
        requireActiveReservation(reference);
        BigDecimal price = railwayService.calculatePrice(
                newTrain, newType, newPassenger, card, travellingWithChild);
        if (reservationCoupons.containsKey(reference)) {
            price = promotionService.reapplyIssuedCoupon(price, reservationCoupons.get(reference));
        }
        Booking edited = new Booking(reference, newTrain, newType, price, BookingStatus.ACTIVE);
        reservations.put(reference, edited);
        reservationPassengers.put(reference, newPassenger);
        reservationRailcards.put(reference, card);
        reservationChildTravel.put(reference, travellingWithChild);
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

    private String generateReference() {
        String reference;
        do {
            reference = "RB-" + UUID.randomUUID().toString()
                    .substring(0, BOOKING_REFERENCE_LENGTH).toUpperCase(Locale.ROOT);
        } while (reservations.containsKey(reference));
        return reference;
    }
}
