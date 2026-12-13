package io.github.torres274.payments.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 120)
    private String gatewayIntentId;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Payment() {
        // JPA
    }

    public Payment(String gatewayIntentId, long amountMinor, String currency, Instant now) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        this.id = UUID.randomUUID();
        this.gatewayIntentId = Objects.requireNonNull(gatewayIntentId);
        this.amountMinor = amountMinor;
        this.currency = Objects.requireNonNull(currency);
        this.status = PaymentStatus.REQUIRES_ACTION;
        this.updatedAt = now;
    }

    /** Moves to the new status. Same status twice does nothing. A finished payment can never change. */
    public void moveTo(PaymentStatus next, Instant now) {
        if (status == next) {
            return;
        }
        if (!status.canTransitionTo(next)) {
            throw new PaymentAnomalyException("Illegal transition " + status + " -> " + next + " for payment " + id);
        }
        status = next;
        updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getGatewayIntentId() {
        return gatewayIntentId;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
