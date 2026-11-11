package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationServiceTest {
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2025-01-15T12:00:00Z"), ZoneOffset.UTC);

    private RailwayService railwayService;
    private CustomerService customerService;
    private PromotionService promotionService;
    private ReservationService reservationService;
    private Train train;
    private Passenger passenger;
    private CustomerProfile customer;

    @BeforeEach
    void setUp() {
        railwayService = new RailwayService(List.of(createTrain()));
        customerService = new CustomerService();
        promotionService = new PromotionService(customerService, FIXED_CLOCK);
        reservationService = new ReservationService(railwayService, promotionService);
        train = createTrain();
        passenger = createAdultPassenger();
        customer = addCustomer();
    }

    private Train createTrain() {
        return new Train("T001", "Plovdiv", LocalTime.of(8, 0), 100);
    }

    private Passenger createAdultPassenger() {
        return new Passenger(30, PassengerType.ADULT, false);
    }

    private CustomerProfile addCustomer() {
        return customerService.addCustomer("Jane", "Doe", "jane@example.com",
                "1234567890", LocalDate.of(1990, 1, 15));
    }

    private Booking createStandaloneReservation() {
        return reservationService.createReservation(null, train, TicketType.ONE_WAY,
                passenger, Railcard.NONE, false, null);
    }

    @Nested
    class ConstructorTests {
        @Test
        void shouldRejectNullRailwayService() {
            // Given
            RailwayService missingRailwayService = null;

            // When & Then
            assertThrows(NullPointerException.class, () -> new ReservationService(missingRailwayService));
        }

        @Test
        void shouldAllowMissingPromotionServiceForStandaloneReservations() {
            // Given
            ReservationService service = new ReservationService(railwayService);

            // When
            Booking booking = service.createReservation(null, train, TicketType.ONE_WAY,
                    passenger, Railcard.NONE, false, null);

            // Then
            assertEquals(BookingStatus.ACTIVE, booking.getStatus());
        }
    }

    @Nested
    class CreateReservationTests {
        @Test
        void shouldCreateAndStoreStandaloneReservation() {
            // When
            Booking booking = createStandaloneReservation();

            // Then
            assertNotNull(booking.getReference());
            assertTrue(booking.getReference().matches("RB-[A-F0-9]{8}"));
            assertEquals(BookingStatus.ACTIVE, booking.getStatus());
            assertEquals(new BigDecimal("20.00"), booking.getPrice());
            assertEquals(booking, reservationService.viewReservation(booking.getReference()));
            assertEquals(passenger, reservationService.viewPassenger(booking.getReference()));
            assertEquals(1, reservationService.viewReservations().size());
        }

        @Test
        void shouldTreatBlankCouponAsNoCoupon() {
            // Given
            String blankCoupon = "  ";

            // When
            Booking booking = reservationService.createReservation(null, train, TicketType.ONE_WAY,
                    passenger, Railcard.NONE, false, blankCoupon);

            // Then
            assertEquals(new BigDecimal("20.00"), booking.getPrice());
            assertNull(reservationService.viewCoupon(booking.getReference()));
        }

        @Test
        void shouldCreateCustomerLinkedReservationWithoutCoupon() {
            // When
            Booking booking = reservationService.createReservation(customer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, null);

            // Then
            assertEquals(List.of(booking),
                    reservationService.viewReservationsForCustomer(customer.getId()));
        }

        @Test
        void shouldApplyCouponAndStoreCouponForCustomerReservation() {
            // Given
            String couponCode = "WELCOME10";

            // When
            Booking booking = reservationService.createReservation(customer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, couponCode);

            // Then
            assertEquals(new BigDecimal("18.00"), booking.getPrice());
            assertEquals(CouponCode.WELCOME_10,
                    reservationService.viewCoupon(booking.getReference()));
        }

        @Test
        void shouldRejectCouponWhenNoPromotionServiceIsConfigured() {
            // Given
            ReservationService service = new ReservationService(railwayService);

            // When & Then
            assertThrows(IllegalStateException.class, () -> service.createReservation(
                    null, train, TicketType.ONE_WAY, passenger, Railcard.NONE, false, "SAVE5"));
        }

        @Test
        void shouldRejectCustomerReservationWhenNoPromotionServiceIsConfigured() {
            // Given
            ReservationService service = new ReservationService(railwayService);

            // When & Then
            assertThrows(IllegalStateException.class, () -> service.createReservation(
                    "customer-id", train, TicketType.ONE_WAY, passenger,
                    Railcard.NONE, false, null));
        }

        @Test
        void shouldRejectBlankCustomerId() {
            // Given
            String blankCustomerId = " ";

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    blankCustomerId, train, TicketType.ONE_WAY, passenger, Railcard.NONE, false, null));
        }

        @Test
        void shouldRejectUnknownCustomerId() {
            // Given
            String unknownCustomerId = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    unknownCustomerId, train, TicketType.ONE_WAY, passenger, Railcard.NONE, false, null));
        }

        @Test
        void shouldRejectCouponWhenCustomerIsNotProvided() {
            // Given
            String couponCode = "SAVE5";

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    null, train, TicketType.ONE_WAY, passenger, Railcard.NONE, false, couponCode));
        }

        @Test
        void shouldRejectUnknownCouponCode() {
            // Given
            String unknownCouponCode = "NOTACODE";

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    customer.getId(), train, TicketType.ONE_WAY, passenger,
                    Railcard.NONE, false, unknownCouponCode));
        }

        @Test
        void shouldRejectWelcomeCouponAfterFirstReservation() {
            // Given
            reservationService.createReservation(customer.getId(), train, TicketType.ONE_WAY,
                    passenger, Railcard.NONE, false, null);

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    customer.getId(), train, TicketType.ONE_WAY, passenger,
                    Railcard.NONE, false, "WELCOME10"));
        }

        @Test
        void shouldNotStoreReservationWhenCouponIsRejected() {
            // Given
            Booking existingBooking = reservationService.createReservation(customer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, null);

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    customer.getId(), train, TicketType.ONE_WAY, passenger,
                    Railcard.NONE, false, "WELCOME10"));
            assertEquals(List.of(existingBooking), reservationService.viewReservations());
        }

        @Test
        void shouldRejectNullPassengerAndNotStoreReservation() {
            // Given
            Passenger missingPassenger = null;

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.createReservation(
                    null, train, TicketType.ONE_WAY, missingPassenger,
                    Railcard.NONE, false, null));

            // A reservation is stored only after successful price calculation.
            assertTrue(reservationService.viewReservations().isEmpty());
        }
    }

    @Nested
    class ViewReservationTests {
        @Test
        void shouldRejectUnknownReservationReference() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewReservation(unknownReference));
        }

        @Test
        void shouldReturnReservationHistoryAsUnmodifiableList() {
            // Given
            Booking booking = createStandaloneReservation();

            // When
            List<Booking> history = reservationService.viewReservations();

            // Then
            assertEquals(List.of(booking), history);
            assertThrows(UnsupportedOperationException.class, history::clear);
        }

        @Test
        void shouldReturnOnlyReservationsForRequestedCustomer() {
            // Given
            CustomerProfile anotherCustomer = addCustomer();
            Booking first = reservationService.createReservation(customer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, null);
            reservationService.createReservation(anotherCustomer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, null);

            // When
            List<Booking> customerHistory =
                    reservationService.viewReservationsForCustomer(customer.getId());

            // Then
            assertEquals(List.of(first),
                    customerHistory);
        }

        @Test
        void shouldReturnEmptyCustomerHistoryWhenCustomerHasNoReservations() {
            // When
            List<Booking> customerHistory =
                    reservationService.viewReservationsForCustomer(customer.getId());

            // Then
            assertTrue(customerHistory.isEmpty());
        }

        @Test
        void shouldRejectCustomerHistoryWithoutPromotionService() {
            // Given
            ReservationService service = new ReservationService(railwayService);

            // When & Then
            assertThrows(IllegalStateException.class,
                    () -> service.viewReservationsForCustomer(customer.getId()));
        }

        @Test
        void shouldRejectUnknownCustomerWhenViewingHistory() {
            // Given
            String unknownCustomerId = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewReservationsForCustomer(unknownCustomerId));
        }

        @Test
        void shouldReturnPassengerForReservation() {
            // Given
            Booking booking = createStandaloneReservation();

            // When
            Passenger storedPassenger =
                    reservationService.viewPassenger(booking.getReference());

            // Then
            assertEquals(passenger, storedPassenger);
        }

        @Test
        void shouldRejectPassengerLookupForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewPassenger(unknownReference));
        }

        @Test
        void shouldRejectPassengerLookupWhenPassengerRecordIsMissing() throws ReflectiveOperationException {
            // Given
            Booking booking = createStandaloneReservation();
            Field passengerMapField =
                    ReservationService.class.getDeclaredField("reservationPassengers");
            passengerMapField.setAccessible(true);
            Map<?, ?> passengerMap = (Map<?, ?>) passengerMapField.get(reservationService);
            passengerMap.remove(booking.getReference());

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewPassenger(booking.getReference()));
        }

        @Test
        void shouldReturnRailcardStoredForReservation() {
            // Given
            Booking booking = reservationService.createReservation(null, train,
                    TicketType.ONE_WAY, createAdultPassenger(), Railcard.FAMILY, true, null);

            // When
            Railcard railcard = reservationService.viewRailcard(booking.getReference());

            // Then
            assertEquals(Railcard.FAMILY, railcard);
        }

        @Test
        void shouldRejectRailcardLookupForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewRailcard(unknownReference));
        }

        @Test
        void shouldReturnWhetherReservationIncludesChildTravel() {
            // Given
            Booking withChild = reservationService.createReservation(null, train,
                    TicketType.ONE_WAY, createAdultPassenger(), Railcard.FAMILY, true, null);
            Booking withoutChild = createStandaloneReservation();

            // When
            boolean childIncluded = reservationService.viewTravellingWithChild(withChild.getReference());
            boolean childNotIncluded =
                    reservationService.viewTravellingWithChild(withoutChild.getReference());

            // Then
            assertTrue(childIncluded);
            assertFalse(childNotIncluded);
        }

        @Test
        void shouldRejectChildTravelLookupForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewTravellingWithChild(unknownReference));
        }

        @Test
        void shouldReturnNullCouponWhenReservationHasNoCoupon() {
            // Given
            Booking booking = createStandaloneReservation();

            // When
            CouponCode coupon = reservationService.viewCoupon(booking.getReference());

            // Then
            assertNull(coupon);
        }

        @Test
        void shouldRejectCouponLookupForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.viewCoupon(unknownReference));
        }
    }

    @Nested
    class EditReservationTests {
        @Test
        void shouldRecalculateReservationPriceAndKeepReference() {
            // Given
            Booking original = createStandaloneReservation();
            Train replacementTrain = new Train("T002", "Varna", LocalTime.of(8, 0), 150);
            Passenger replacementPassenger =
                    new Passenger(12, PassengerType.CHILD, false);

            // When
            Booking edited = reservationService.editReservation(original.getReference(),
                    replacementTrain, TicketType.ROUND_TRIP, replacementPassenger,
                    Railcard.NONE, false);

            // Then
            assertEquals(original.getReference(), edited.getReference());
            assertEquals(new BigDecimal("30.00"), edited.getPrice());
            assertEquals(replacementTrain, edited.getTrain());
            assertEquals(TicketType.ROUND_TRIP, edited.getTicketType());
            assertEquals(replacementPassenger,
                    reservationService.viewPassenger(original.getReference()));
        }

        @Test
        void shouldReapplyCouponWhenEditingReservation() {
            // Given
            Booking original = reservationService.createReservation(customer.getId(), train,
                    TicketType.ONE_WAY, passenger, Railcard.NONE, false, "SAVE5");
            Train replacementTrain = new Train("T002", "Varna", LocalTime.of(8, 0), 150);

            // When
            Booking edited = reservationService.editReservation(original.getReference(),
                    replacementTrain, TicketType.ONE_WAY, passenger, Railcard.NONE, false);

            // Then
            assertEquals(new BigDecimal("28.50"), edited.getPrice());
            assertEquals(original.getReference(), edited.getReference());
            assertEquals(CouponCode.SAVE_5,
                    reservationService.viewCoupon(edited.getReference()));
        }

        @Test
        void shouldRejectEditForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class, () -> reservationService.editReservation(
                    unknownReference, train, TicketType.ONE_WAY, passenger, Railcard.NONE, false));
        }

        @Test
        void shouldRejectEditForCancelledReservation() {
            // Given
            Booking booking = createStandaloneReservation();
            reservationService.cancelReservation(booking.getReference());

            // When & Then
            assertThrows(IllegalStateException.class, () -> reservationService.editReservation(
                    booking.getReference(), train, TicketType.ONE_WAY,
                    passenger, Railcard.NONE, false));
        }
    }

    @Nested
    class CancelReservationTests {
        @Test
        void shouldCancelReservationAndKeepItInHistory() {
            // Given
            Booking booking = createStandaloneReservation();

            // When
            Booking cancelled = reservationService.cancelReservation(booking.getReference());

            // Then
            assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
            assertEquals(booking.getReference(), cancelled.getReference());
            assertEquals(booking.getPrice(), cancelled.getPrice());
            assertEquals(cancelled, reservationService.viewReservations().get(0));
            assertEquals(cancelled, reservationService.viewReservation(booking.getReference()));
        }

        @Test
        void shouldRejectCancellationForUnknownReservation() {
            // Given
            String unknownReference = "unknown";

            // When & Then
            assertThrows(IllegalArgumentException.class,
                    () -> reservationService.cancelReservation(unknownReference));
        }

        @Test
        void shouldRejectCancellingReservationMoreThanOnce() {
            // Given
            Booking booking = createStandaloneReservation();
            reservationService.cancelReservation(booking.getReference());

            // When & Then
            assertThrows(IllegalStateException.class,
                    () -> reservationService.cancelReservation(booking.getReference()));
        }
    }
}
