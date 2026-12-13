package io.github.torres274.payments.payment;

/** The gateway's data contradicts ours. Retrying won't help, a person has to look at it. */
public class PaymentAnomalyException extends RuntimeException {

    public PaymentAnomalyException(String message) {
        super(message);
    }
}
