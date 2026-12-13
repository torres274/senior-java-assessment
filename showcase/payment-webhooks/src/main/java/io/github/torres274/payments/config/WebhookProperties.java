package io.github.torres274.payments.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param signingSecret the secret shared with the payment provider
 * @param tolerance     how old a signed request can be before it is rejected (replay protection)
 * @param maxAttempts   how many times an event is retried before it is marked FAILED
 * @param retryDelay    how long to wait before retrying an event
 */
@ConfigurationProperties(prefix = "payments.webhooks")
public record WebhookProperties(String signingSecret, Duration tolerance, int maxAttempts, Duration retryDelay) {
}
