package org.lotus.edu.payment.tracker;

import org.lotus.edu.payment.Payment;
import org.lotus.edu.payment.tracker.history.CardPaymentHistory;
import org.lotus.edu.payment.tracker.history.SortedCardPaymentHistory;
import org.lotus.edu.payment.tracker.history.ThreadSafeCardPaymentHistory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * Thread-safe payment tracker that keeps track of the payment history for each card token.
 */
public class InMemoryPaymentTracker implements PaymentTracker {
    private final ConcurrentMap<String, CardPaymentHistory> history;

    public InMemoryPaymentTracker() {
        this.history = new ConcurrentHashMap<>();
    }

    @Override
    public void register(Payment payment) {
        checkArgument(payment != null, "payment should not be null");
        history.compute(payment.cardToken(), (cardToken, cardHistory) -> {
            if (cardHistory == null) {
                cardHistory = createPaymentHistory(cardToken);
            }
            cardHistory.register(payment);
            return cardHistory;
        });
    }

    private CardPaymentHistory createPaymentHistory(String cardToken) {
        return new ThreadSafeCardPaymentHistory(new SortedCardPaymentHistory(cardToken));
    }

    @Override
    public int getCardCount(Payment payment, Duration duration) {
        checkArgument(payment != null, "payment should not be null");
        checkArgument(duration != null && duration.isPositive(), "duration should be positive");

        final CardPaymentHistory cardPaymentHistory = history.get(payment.cardToken());
        if (cardPaymentHistory == null) {
            return 0;
        }

        final Instant toTime = payment.timestamp();
        final Instant fromTime = toTime.minus(duration);
        return cardPaymentHistory.getCount(fromTime, toTime);
    }

    @Override
    public void evictOlderThan(Instant cutoffTime) {
        checkArgument(cutoffTime != null, "cutoffTime should not be null");

        for (String cardToken : history.keySet()) {
            history.computeIfPresent(cardToken, (_, cardPaymentHistory) -> {
                cardPaymentHistory.evictOlderThan(cutoffTime);
                return cardPaymentHistory.isEmpty() ? null : cardPaymentHistory;
            });
        }
    }
}
