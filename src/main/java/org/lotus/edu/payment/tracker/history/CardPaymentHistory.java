package org.lotus.edu.payment.tracker.history;

import org.lotus.edu.payment.Payment;

import java.time.Instant;

public interface CardPaymentHistory {

    /**
     * Registers a payment for the card.
     */
    void register(Payment payment);

    /**
     * Returns the number of payments for the card within the specified time range.
     * @param fromTime the start time of the time range
     * @param toTime the end time of the time range
     * @return the number of payments within the specified time range
     */
    int getCount(Instant fromTime, Instant toTime);

    /**
     * Evicts payments older than the specified cutoff time.
     * @param cutoffTime the end time of the time range for evicting payments
     * @return true if card history is empty, all payments evicted
     */
    boolean evictOlderThan(Instant cutoffTime);

    /**
     * Checks if the card history is empty.
     * @return true if the card history is empty, false otherwise
     */
    boolean isEmpty();
}
