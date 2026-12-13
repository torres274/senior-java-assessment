package io.github.torres274.payments.gateway;

import io.github.torres274.payments.payment.PaymentStatus;

/** The payment gateway's authoritative view of a payment intent, obtained by an authenticated GET. */
public record GatewayIntent(String id, PaymentStatus status, long amountMinor, String currency) {
}
