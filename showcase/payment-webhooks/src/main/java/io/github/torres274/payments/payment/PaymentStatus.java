package io.github.torres274.payments.payment;

/** SUCCEEDED, FAILED and CANCELED are final: once there, the payment never changes. */
public enum PaymentStatus {
    REQUIRES_ACTION,
    PROCESSING,
    SUCCEEDED,
    FAILED,
    CANCELED;

    public boolean isFinal() {
        return this == SUCCEEDED || this == FAILED || this == CANCELED;
    }

    public boolean canTransitionTo(PaymentStatus next) {
        return !isFinal() && next != this;
    }
}
