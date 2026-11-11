package com.railway;

import java.math.BigDecimal;

public final class Booking {
    private final String reference;
    private final Train train;
    private final TicketType ticketType;
    private final BigDecimal price;
    private final BookingStatus status;
    
    public Booking(String reference, Train train, TicketType ticketType, BigDecimal price, BookingStatus status) {
        if (reference == null || reference.isBlank() || train == null || ticketType == null
                || price == null || price.signum() < 0 || status == null) {
            throw new IllegalArgumentException("Invalid booking details");
        }

        this.reference = reference;
        this.train = train;
        this.ticketType = ticketType;
        this.price = price;
        this.status = status;
    }
    public String getReference() { return reference; }
    public Train getTrain() { return train; }
    public TicketType getTicketType() { return ticketType; }
    public BigDecimal getPrice() { return price; }
    public BookingStatus getStatus() { return status; }
}
