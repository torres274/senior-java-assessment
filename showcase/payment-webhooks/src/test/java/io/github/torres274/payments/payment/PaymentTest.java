package io.github.torres274.payments.payment;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static io.github.torres274.payments.payment.PaymentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    @Test
    void canMoveFromProcessingToSucceeded() {
        Payment payment = new Payment("pi_1", 5_000, "USD", NOW);
        payment.moveTo(PROCESSING, NOW);
        payment.moveTo(SUCCEEDED, NOW);
        assertThat(payment.getStatus()).isEqualTo(SUCCEEDED);
    }

    @Test
    void sameStatusTwiceIsFine() {
        Payment payment = new Payment("pi_1", 5_000, "USD", NOW);
        payment.moveTo(SUCCEEDED, NOW);
        payment.moveTo(SUCCEEDED, NOW);
        assertThat(payment.getStatus()).isEqualTo(SUCCEEDED);
    }

    @Test
    void aSucceededPaymentCannotFail() {
        Payment payment = new Payment("pi_1", 5_000, "USD", NOW);
        payment.moveTo(SUCCEEDED, NOW);
        assertThatThrownBy(() -> payment.moveTo(FAILED, NOW)).isInstanceOf(PaymentAnomalyException.class);
    }
}
