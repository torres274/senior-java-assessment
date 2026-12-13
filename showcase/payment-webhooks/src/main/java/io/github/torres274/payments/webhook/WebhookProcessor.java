package io.github.torres274.payments.webhook;

import io.github.torres274.payments.config.WebhookProperties;
import io.github.torres274.payments.gateway.GatewayIntent;
import io.github.torres274.payments.gateway.GatewayUnavailableException;
import io.github.torres274.payments.gateway.PaymentGatewayClient;
import io.github.torres274.payments.payment.PaymentAnomalyException;
import io.github.torres274.payments.payment.PaymentReconciler;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Step 2, in the background: for each pending event, ask the gateway for the real state of the payment
 * and apply it. The webhook only tells us "something changed"; the gateway tells us what.
 */
@Service
public class WebhookProcessor {

    private final WebhookEventRepository events;
    private final PaymentGatewayClient gateway;
    private final PaymentReconciler reconciler;
    private final WebhookProperties properties;
    private final Clock clock;

    public WebhookProcessor(WebhookEventRepository events, PaymentGatewayClient gateway, PaymentReconciler reconciler,
                            WebhookProperties properties, Clock clock) {
        this.events = events;
        this.gateway = gateway;
        this.reconciler = reconciler;
        this.properties = properties;
        this.clock = clock;
    }

    /** @return how many events were handled */
    public int processPending() {
        var pending = events.findTop20ByStateAndNextAttemptAtLessThanEqualOrderByNextAttemptAt(
                WebhookEventState.PENDING, clock.instant());
        for (WebhookEvent event : pending) {
            process(event);
            events.save(event);
        }
        return pending.size();
    }

    private void process(WebhookEvent event) {
        try {
            GatewayIntent intent = gateway.fetchIntent(event.getIntentId());
            boolean known = reconciler.reconcile(intent);
            event.finish(known ? WebhookEventState.PROCESSED : WebhookEventState.UNMATCHED);
        } catch (GatewayUnavailableException e) {
            // Temporary problem: try again later, up to maxAttempts.
            if (event.getAttempts() + 1 >= properties.maxAttempts()) {
                event.fail(e.getMessage());
            } else {
                event.retryLater(clock.instant().plus(properties.retryDelay()), e.getMessage());
            }
        } catch (PaymentAnomalyException e) {
            // The data is wrong, retrying won't fix it.
            event.fail(e.getMessage());
        }
    }
}
