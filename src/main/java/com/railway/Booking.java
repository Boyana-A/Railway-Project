package com.railway;

import java.math.BigDecimal;

public class Booking {
    private final String reference;
    private final Train train;
    private final TicketType ticketType;
    private final BigDecimal price;

    public Booking(String reference, Train train, TicketType ticketType, BigDecimal price) {
        this.reference = reference;
        this.train = train;
        this.ticketType = ticketType;
        this.price = price;
    }
    public String getReference() { return reference; }
    public Train getTrain() { return train; }
    public TicketType getTicketType() { return ticketType; }
    public BigDecimal getPrice() { return price; }
}
