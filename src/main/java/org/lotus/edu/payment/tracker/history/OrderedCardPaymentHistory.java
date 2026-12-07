package org.lotus.edu.payment.tracker.history;

import org.lotus.edu.payment.Payment;

import java.time.Instant;
import java.util.ArrayDeque;

import static com.google.common.base.Preconditions.checkArgument;

public class OrderedCardPaymentHistory extends AbstractCardPaymentHistory {
    private final ArrayDeque<Payment> history;

    public OrderedCardPaymentHistory(final String cardToken) {
        super(cardToken);
        this.history = new ArrayDeque<>();
    }

    @Override
    public void register(Payment payment) {
        checkArgument(payment != null, "payment should not be null");
        checkArgument(cardToken.equals(payment.cardToken()), "cardToken does not match");

        history.add(payment);
    }

    @Override
    public int getCount(Instant fromTime, Instant toTime) {
        checkArgument(fromTime != null, "fromTime should not be null");
        checkArgument(toTime != null, "toTime should not be null");
        checkArgument(!fromTime.isAfter(toTime), "fromTime should not be after toTime");

        int count = 0;
        for (Payment prevPayment : history) {
            if (!prevPayment.timestamp().isBefore(fromTime) && !prevPayment.timestamp().isAfter(toTime)) {
                count += 1;
            }
        }
        return count;

    }

    @Override
    public boolean evictOlderThan(Instant cutoffTime) {
        checkArgument(cutoffTime != null, "cutoffTime should not be null");
        history.removeIf(p -> p.timestamp().isBefore(cutoffTime));
        return history.isEmpty();
    }

    @Override
    public boolean isEmpty() {
        return history.isEmpty();
    }
}
