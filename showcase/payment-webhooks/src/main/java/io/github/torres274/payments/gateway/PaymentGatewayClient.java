package io.github.torres274.payments.gateway;

/**
 * Read-only port to the payment provider. The HTTP adapter is intentionally out of scope for this showcase;
 * tests use an in-memory fake.
 */
public interface PaymentGatewayClient {

    /**
     * @throws GatewayUnavailableException on timeouts, 5xx or rate limiting: the caller retries later
     */
    GatewayIntent fetchIntent(String intentId);
}
