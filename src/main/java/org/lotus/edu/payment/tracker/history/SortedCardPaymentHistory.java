package org.lotus.edu.payment.tracker.history;

import org.lotus.edu.payment.Payment;

import java.time.Instant;
import java.util.NavigableMap;
import java.util.TreeMap;

import static com.google.common.base.Preconditions.checkArgument;

public class SortedCardPaymentHistory extends AbstractCardPaymentHistory {
    private final NavigableMap<Instant, Integer> history;

    public SortedCardPaymentHistory(final String cardToken) {
        super(cardToken);
        this.history = new TreeMap<>();
    }

    @Override
    public void register(Payment payment) {
        checkArgument(payment != null, "payment should not be null");
        checkArgument(cardToken.equals(payment.cardToken()), "cardToken does not match");

        history.merge(payment.timestamp(), 1, Integer::sum);
    }

    @Override
    public int getCount(Instant fromTime, Instant toTime) {
        checkArgument(fromTime != null, "fromTime should not be null");
        checkArgument(toTime != null, "toTime should not be null");
        checkArgument(!fromTime.isAfter(toTime), "fromTime should not be after toTime");

        NavigableMap<Instant, Integer> selectedHistory = history.subMap(fromTime, true, toTime, true);
        int count = 0;
        for (int value : selectedHistory.values()) {
            count += value;
        }
        return count;
    }

    @Override
    public boolean evictOlderThan(Instant cutoffTime) {
        checkArgument(cutoffTime != null, "cutoffTime should not be null");

        history.headMap(cutoffTime, false).clear();
        return history.isEmpty();
    }

    @Override
    public boolean isEmpty() {
        return history.isEmpty();
    }
}
