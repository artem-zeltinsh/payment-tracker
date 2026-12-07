package org.lotus.edu.payment.tracker.history;

import org.lotus.edu.payment.Payment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static java.math.BigDecimal.ZERO;

public class SortedCardPaymentHistory extends AbstractCardPaymentHistory {
    private static final Comparator<Payment> timestampComparator = Comparator.comparing(Payment::timestamp);
    private final List<Payment> history;

    public SortedCardPaymentHistory(final String cardToken) {
        super(cardToken);
        this.history = new ArrayList<>();
    }

    @Override
    public void register(Payment payment) {
        checkArgument(payment != null, "payment should not be null");
        checkArgument(cardToken.equals(payment.cardToken()), "cardToken does not match");

        if (history.isEmpty() || !payment.timestamp().isBefore(history.getLast().timestamp())) {
            history.add(payment);
            return;
        }

        int foundIndex = Collections.binarySearch(history, payment, timestampComparator);
        int insertIndex = foundIndex >= 0 ? findLastOccurrence(foundIndex, payment.timestamp()) + 1 : -(foundIndex + 1);
        history.add(insertIndex, payment);

    }

    @Override
    public int getCount(Instant fromTime, Instant toTime) {
        checkArgument(fromTime != null, "fromTime cannot be null");
        checkArgument(toTime != null, "toTime cannot be null");
        checkArgument(!fromTime.isAfter(toTime), "fromTime should not be after toTime");

        if (history.isEmpty()) {
            return 0;
        }

        Payment dummyFrom = new Payment(cardToken, fromTime, ZERO);
        int indexFrom = Collections.binarySearch(history, dummyFrom, timestampComparator);
        int lowerBound = indexFrom >= 0 ? findFirstOccurrence(indexFrom, fromTime) : -(indexFrom + 1);

        if (lowerBound >= history.size()) {
            return 0;
        }

        Payment dummyTo = new Payment(cardToken, toTime, ZERO);
        int indexTo = Collections.binarySearch(history, dummyTo, timestampComparator);
        int upperBound = indexTo >= 0 ? findLastOccurrence(indexTo, toTime) : -(indexTo + 1) - 1;

        if (lowerBound > upperBound || upperBound < 0) {
            return 0;
        }

        return upperBound - lowerBound + 1;
    }

    @Override
    public boolean evictOlderThan(Instant cutoffTime) {
        checkArgument(cutoffTime != null, "cutoffTime should not be null");

        if (history.isEmpty()) {
            return true;
        }

        Payment dummyCutoff = new Payment(cardToken, cutoffTime, ZERO);
        int indexTo = Collections.binarySearch(history, dummyCutoff, timestampComparator);
        int cutoffIndex = indexTo >= 0 ? findFirstOccurrence(indexTo, cutoffTime) : -(indexTo + 1);

        if (cutoffIndex > 0) {
            history.subList(0, cutoffIndex).clear();
        }
        return history.isEmpty();
    }

    @Override
    public boolean isEmpty() {
        return history.isEmpty();
    }

    /**
     * Finds the index of the first element with the given timestamp.
     */
    private int findFirstOccurrence(int index, Instant target) {
        int foundIndex = index;
        while (foundIndex > 0 && history.get(foundIndex - 1).timestamp().equals(target)) {
            foundIndex -= 1;
        }
        return foundIndex;
    }

    /**
     * Finds the index of the last element with the given timestamp.
     */
    private int findLastOccurrence(int index, Instant target) {
        int foundIndex = index;
        int maxIndex = history.size() - 1;
        while (foundIndex < maxIndex && history.get(foundIndex + 1).timestamp().equals(target)) {
            foundIndex += 1;
        }
        return foundIndex;
    }
}
