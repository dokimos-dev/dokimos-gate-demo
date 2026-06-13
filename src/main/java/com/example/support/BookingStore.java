package com.example.support;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An in-memory booking store. It stands in for the database a real support agent would call, so the
 * demo has something concrete for its tools to read and change without external infrastructure. Each
 * test builds a fresh store, so a cancellation in one run never leaks into the next.
 */
public final class BookingStore {

    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();

    /** Builds a store seeded with the demo's sample bookings, all confirmed. */
    public static BookingStore withSampleData() {
        BookingStore store = new BookingStore();
        store.put(new Booking("123-456", "ZRH -> JFK", "2026-07-02", Booking.Status.CONFIRMED));
        store.put(new Booking("789-012", "LHR -> SFO", "2026-08-14", Booking.Status.CONFIRMED));
        store.put(new Booking("555-001", "BER -> NRT", "2026-09-09", Booking.Status.CONFIRMED));
        return store;
    }

    private void put(Booking booking) {
        bookings.put(booking.number(), booking);
    }

    /**
     * Returns the booking with the given number, or {@code null} when none exists.
     *
     * @param number the booking number
     * @return the booking, or null
     */
    public Booking find(String number) {
        return bookings.get(number);
    }

    /**
     * Cancels the booking with the given number and returns the updated booking, or {@code null}
     * when no booking has that number. Cancelling an already-cancelled booking returns it unchanged.
     *
     * @param number the booking number
     * @return the cancelled booking, or null
     */
    public Booking cancel(String number) {
        return bookings.computeIfPresent(number, (n, booking) -> booking.cancelled());
    }
}
