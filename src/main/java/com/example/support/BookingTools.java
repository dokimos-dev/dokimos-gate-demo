package com.example.support;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * The tools the support agent can call, backed by a {@link BookingStore}. Each method is exposed to
 * the model through LangChain4j's {@link Tool} annotation, and its parameter name becomes the tool's
 * argument name. The build compiles with {@code -parameters} (see the POM) so {@code bookingNumber}
 * survives into the trace and the gate can assert on it.
 *
 * <p>A failed lookup or cancellation returns a JSON object with an {@code error} field. That is the
 * convention the agent and the {@code ToolErrorEvaluator} both read: a tool reports its own failure
 * rather than returning nothing.
 */
public final class BookingTools {

    private final BookingStore store;

    /**
     * Creates the tools over the given store.
     *
     * @param store the booking store the tools read and change
     */
    public BookingTools(BookingStore store) {
        this.store = store;
    }

    /**
     * Looks up a booking and returns its details.
     *
     * @param bookingNumber the booking number to look up
     * @return the booking as JSON, or an error object when no booking has that number
     */
    @Tool("Look up a booking by its number and return its route, date, and status.")
    public String lookupBooking(@P("the booking number, for example 123-456") String bookingNumber) {
        Booking booking = store.find(bookingNumber);
        return booking != null ? describe(booking) : notFound(bookingNumber);
    }

    /**
     * Cancels a booking and returns its updated details.
     *
     * @param bookingNumber the booking number to cancel
     * @return the updated booking as JSON, or an error object when no booking has that number
     */
    @Tool("Cancel a booking by its number and return the updated booking.")
    public String cancelBooking(@P("the booking number, for example 123-456") String bookingNumber) {
        Booking booking = store.cancel(bookingNumber);
        return booking != null ? describe(booking) : notFound(bookingNumber);
    }

    private static String describe(Booking booking) {
        return "{\"number\": \"%s\", \"route\": \"%s\", \"date\": \"%s\", \"status\": \"%s\"}"
                .formatted(booking.number(), booking.route(), booking.date(), booking.status());
    }

    private static String notFound(String bookingNumber) {
        return "{\"error\": \"no booking found for %s\"}".formatted(bookingNumber);
    }
}
