package com.example.support;

/**
 * A flight booking held in the in-memory {@link BookingStore}.
 *
 * @param number the booking number, for example {@code 123-456}
 * @param route  the flight route, for example {@code ZRH -> JFK}
 * @param date   the departure date in {@code YYYY-MM-DD} form
 * @param status the current lifecycle state
 */
public record Booking(String number, String route, String date, Status status) {

    /** The lifecycle state of a booking. */
    public enum Status {
        CONFIRMED,
        CANCELLED
    }

    /** Returns a copy of this booking in the {@link Status#CANCELLED} state. */
    public Booking cancelled() {
        return new Booking(number, route, date, Status.CANCELLED);
    }
}
