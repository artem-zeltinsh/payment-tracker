package org.lotus.edu.payment.tracker.history;

import static com.google.common.base.Preconditions.checkArgument;

public abstract class AbstractCardPaymentHistory implements CardPaymentHistory {
    protected final String cardToken;

    public AbstractCardPaymentHistory(String cardToken) {
        checkArgument(cardToken != null, "cardToken should not be null");
        this.cardToken = cardToken;
    }
}
