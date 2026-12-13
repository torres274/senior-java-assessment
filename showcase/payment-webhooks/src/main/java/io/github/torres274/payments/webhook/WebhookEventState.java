package io.github.torres274.payments.webhook;

public enum WebhookEventState {
    /** Saved, waiting to be processed. */
    PENDING,
    /** The payment was updated from the gateway. */
    PROCESSED,
    /** The event is for a payment we don't know. Kept for audit. */
    UNMATCHED,
    /** Gave up: too many errors, or the gateway data doesn't match ours. Needs a person. */
    FAILED
}
