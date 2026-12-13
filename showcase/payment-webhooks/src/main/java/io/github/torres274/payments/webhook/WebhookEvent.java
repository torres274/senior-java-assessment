package io.github.torres274.payments.webhook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * One received webhook. {@code eventId} is unique: the provider may send the same event several times,
 * and the database guarantees we only keep it once.
 */
@Entity
@Table(name = "webhook_events")
public class WebhookEvent {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String intentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WebhookEventState state;

    private int attempts;

    @Column(nullable = false)
    private Instant nextAttemptAt;

    private String lastError;

    protected WebhookEvent() {
        // for JPA
    }

    public WebhookEvent(String eventId, String intentId, Instant now) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.intentId = intentId;
        this.state = WebhookEventState.PENDING;
        this.nextAttemptAt = now;
    }

    void finish(WebhookEventState finalState) {
        this.state = finalState;
        this.attempts++;
        this.lastError = null;
    }

    void retryLater(Instant when, String error) {
        this.attempts++;
        this.nextAttemptAt = when;
        this.lastError = error;
    }

    void fail(String error) {
        this.state = WebhookEventState.FAILED;
        this.attempts++;
        this.lastError = error;
    }

    public UUID getId() { return id; }
    public String getEventId() { return eventId; }
    public String getIntentId() { return intentId; }
    public WebhookEventState getState() { return state; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getLastError() { return lastError; }
}
