package com.railway;

import java.time.LocalTime;

public final class Train {
    private final String id;
    private final String destination;
    private final LocalTime departure;
    private final int distanceKm;

    public Train(String id, String destination, LocalTime departure, int distanceKm) {
        if (id == null || id.isBlank() || destination == null || destination.isBlank()
                || departure == null || distanceKm <= 0) {
            throw new IllegalArgumentException("Invalid train details");
        }
        this.id = id;
        this.destination = destination;
        this.departure = departure;
        this.distanceKm = distanceKm;
    }

    public String getId() { return id; }
    public String getDestination() { return destination; }
    public LocalTime getDeparture() { return departure; }
    public int getDistanceKm() { return distanceKm; }

    @Override public String toString() {
        return id + " - " + destination + " - " + departure + " - " + distanceKm + " km";
    }
}
