package io.github.torres274.payments.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.torres274.payments.config.WebhookProperties;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Step 1, while the provider waits: check the signature, read the ids, save the event, answer.
 * No calls to the gateway here, so the response is fast.
 */
@Service
public class WebhookReceiver {

    public enum Result { ACCEPTED, DUPLICATE, IGNORED, REJECTED }

    private final SignatureVerifier verifier;
    private final WebhookEventRepository events;
    private final ObjectMapper json;
    private final Clock clock;

    public WebhookReceiver(WebhookProperties properties, WebhookEventRepository events, ObjectMapper json, Clock clock) {
        this.verifier = new SignatureVerifier(properties.signingSecret(), properties.tolerance());
        this.events = events;
        this.json = json;
        this.clock = clock;
    }

    public Result receive(String signature, byte[] body) {
        if (!verifier.verify(signature, body, clock.instant())) {
            return Result.REJECTED;
        }

        JsonNode root;
        try {
            root = json.readTree(body);
        } catch (Exception e) {
            return Result.REJECTED;
        }
        String eventId = root.path("id").asText(null);
        String type = root.path("type").asText("");
        String intentId = root.path("data").path("id").asText(null);
        if (eventId == null || intentId == null) {
            return Result.REJECTED;
        }
        if (!type.startsWith("payment_intent.")) {
            return Result.IGNORED; // not for us, but answer 200 so the provider stops sending it
        }

        // We only keep the ids. The status in the payload is NOT trusted: the processor asks the gateway.
        if (events.existsByEventId(eventId)) {
            return Result.DUPLICATE;
        }
        try {
            events.saveAndFlush(new WebhookEvent(eventId, intentId, clock.instant()));
        } catch (DataIntegrityViolationException e) {
            return Result.DUPLICATE; // two copies arrived at the same time; the unique column kept one
        }
        return Result.ACCEPTED;
    }
}
