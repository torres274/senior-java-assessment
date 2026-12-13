package io.github.torres274.payments.support;

import io.github.torres274.payments.gateway.GatewayIntent;
import io.github.torres274.payments.gateway.GatewayUnavailableException;
import io.github.torres274.payments.gateway.PaymentGatewayClient;

import java.util.HashMap;
import java.util.Map;

/** Pretends to be the payment provider's API. */
public class FakeGatewayClient implements PaymentGatewayClient {

    private final Map<String, GatewayIntent> intents = new HashMap<>();
    private boolean down;

    public void put(GatewayIntent intent) {
        intents.put(intent.id(), intent);
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    public void reset() {
        intents.clear();
        down = false;
    }

    @Override
    public GatewayIntent fetchIntent(String intentId) {
        if (down || !intents.containsKey(intentId)) {
            throw new GatewayUnavailableException("Gateway not available");
        }
        return intents.get(intentId);
    }
}
