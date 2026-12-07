package org.lotus.edu.payment.tracker.history;

import org.lotus.edu.payment.Payment;

import java.time.Instant;
import java.util.concurrent.locks.ReentrantLock;

public class ThreadSafeCardPaymentHistory implements CardPaymentHistory {
    private final CardPaymentHistory delegate;
    private final ReentrantLock lock;

    public ThreadSafeCardPaymentHistory(CardPaymentHistory delegate) {
        this.delegate = delegate;
        this.lock = new ReentrantLock();
    }

    @Override
    public void register(Payment payment) {
        lock.lock();
        try {
            delegate.register(payment);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int getCount(Instant fromTime, Instant toTime) {
        lock.lock();
        try {
            return delegate.getCount(fromTime, toTime);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean evictOlderThan(Instant cutoffTime) {
        lock.lock();
        try {
            return delegate.evictOlderThan(cutoffTime);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean isEmpty() {
        lock.lock();
        try {
            return delegate.isEmpty();
        } finally {
            lock.unlock();
        }
    }
}
