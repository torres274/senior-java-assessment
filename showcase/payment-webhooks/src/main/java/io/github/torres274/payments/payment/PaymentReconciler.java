package io.github.torres274.payments.payment;

import io.github.torres274.payments.gateway.GatewayIntent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Applies the gateway's state to our payment, after checking that amount and currency match. */
@Service
public class PaymentReconciler {

    private final PaymentRepository payments;
    private final Clock clock;

    public PaymentReconciler(PaymentRepository payments, Clock clock) {
        this.payments = payments;
        this.clock = clock;
    }

    /** @return false if we have no payment for this intent (webhooks never create payments) */
    @Transactional
    public boolean reconcile(GatewayIntent intent) {
        Payment payment = payments.findByGatewayIntentId(intent.id()).orElse(null);
        if (payment == null) {
            return false;
        }
        if (payment.getAmountMinor() != intent.amountMinor() || !payment.getCurrency().equals(intent.currency())) {
            throw new PaymentAnomalyException("Amount or currency does not match for " + intent.id());
        }
        payment.moveTo(intent.status(), clock.instant());
        return true;
    }
}
