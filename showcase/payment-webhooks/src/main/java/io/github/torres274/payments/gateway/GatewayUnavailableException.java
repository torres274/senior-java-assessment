package io.github.torres274.payments.gateway;

/** A transient failure talking to the gateway. Always safe to retry because fetching an intent is a read. */
public class GatewayUnavailableException extends RuntimeException {

    public GatewayUnavailableException(String message) {
        super(message);
    }
}
