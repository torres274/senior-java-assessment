package io.github.torres274.payments.gateway;

import org.springframework.stereotype.Component;

/**
 * Placeholder adapter until a real provider is wired in: every call is a transient failure, so events simply wait
 * and retry. A real HTTP adapter (or the in-memory fake used by the tests) replaces it as a {@code @Primary} bean.
 */
@Component
class UnconfiguredGatewayClient implements PaymentGatewayClient {

    @Override
    public GatewayIntent fetchIntent(String intentId) {
        throw new GatewayUnavailableException("No payment gateway adapter configured");
    }
}
