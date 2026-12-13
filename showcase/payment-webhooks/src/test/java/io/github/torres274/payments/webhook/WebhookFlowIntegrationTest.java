package io.github.torres274.payments.webhook;

import io.github.torres274.payments.gateway.GatewayIntent;
import io.github.torres274.payments.payment.Payment;
import io.github.torres274.payments.payment.PaymentRepository;
import io.github.torres274.payments.support.FakeGatewayClient;
import io.github.torres274.payments.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import static io.github.torres274.payments.payment.PaymentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sends real HTTP requests to the endpoint, then runs the processor, and checks the database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebhookFlowIntegrationTest {

    private static final String SECRET = "test-secret";

    @TestConfiguration
    static class TestBeans {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(Instant.parse("2026-01-15T10:00:00Z"));
        }

        @Bean
        @Primary
        FakeGatewayClient fakeGateway() {
            return new FakeGatewayClient();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;
    @Autowired FakeGatewayClient gateway;
    @Autowired PaymentRepository payments;
    @Autowired WebhookEventRepository events;
    @Autowired WebhookProcessor processor;

    @BeforeEach
    void cleanUp() {
        events.deleteAll();
        payments.deleteAll();
        gateway.reset();
    }

    @Test
    void validWebhookUpdatesThePayment() throws Exception {
        Payment payment = payments.save(new Payment("pi_123", 2_500, "USD", clock.instant()));
        gateway.put(new GatewayIntent("pi_123", SUCCEEDED, 2_500, "USD"));

        send(event("evt_1", "pi_123")).andExpect(status().isAccepted());
        processor.processPending();

        assertThat(statusOf(payment)).isEqualTo(SUCCEEDED);
        assertThat(onlyEvent().getState()).isEqualTo(WebhookEventState.PROCESSED);
    }

    @Test
    void thePayloadIsNotTrustedTheGatewayIs() throws Exception {
        Payment payment = payments.save(new Payment("pi_123", 2_500, "USD", clock.instant()));
        gateway.put(new GatewayIntent("pi_123", PROCESSING, 2_500, "USD"));

        send(event("evt_1", "pi_123")).andExpect(status().isAccepted()); // payload says "succeeded"
        processor.processPending();

        assertThat(statusOf(payment)).isEqualTo(PROCESSING);
    }

    @Test
    void sameEventTwiceIsSavedOnce() throws Exception {
        send(event("evt_1", "pi_123")).andExpect(status().isAccepted());
        send(event("evt_1", "pi_123")).andExpect(status().isOk());

        assertThat(events.count()).isEqualTo(1);
    }

    @Test
    void badSignatureIsRejected() throws Exception {
        byte[] body = event("evt_1", "pi_123").getBytes(StandardCharsets.UTF_8);
        String fake = SignatureVerifier.sign("wrong-secret", clock.instant().getEpochSecond(), body);

        mvc.perform(post("/webhooks/payments").header(WebhookController.SIGNATURE_HEADER, fake).content(body))
                .andExpect(status().isBadRequest());

        assertThat(events.count()).isZero();
    }

    @Test
    void gatewayDownIsRetriedAndThenMarkedFailed() throws Exception {
        payments.save(new Payment("pi_123", 2_500, "USD", clock.instant()));
        gateway.setDown(true);
        send(event("evt_1", "pi_123")).andExpect(status().isAccepted());

        processor.processPending();
        assertThat(onlyEvent().getState()).isEqualTo(WebhookEventState.PENDING);
        assertThat(onlyEvent().getAttempts()).isEqualTo(1);

        for (int i = 0; i < 2; i++) {
            clock.advance(Duration.ofMinutes(5));
            processor.processPending();
        }
        assertThat(onlyEvent().getState()).isEqualTo(WebhookEventState.FAILED);
    }

    @Test
    void wrongAmountIsMarkedFailedAndPaymentIsNotChanged() throws Exception {
        Payment payment = payments.save(new Payment("pi_123", 2_500, "USD", clock.instant()));
        gateway.put(new GatewayIntent("pi_123", SUCCEEDED, 1, "USD"));

        send(event("evt_1", "pi_123")).andExpect(status().isAccepted());
        processor.processPending();

        assertThat(onlyEvent().getState()).isEqualTo(WebhookEventState.FAILED);
        assertThat(statusOf(payment)).isEqualTo(REQUIRES_ACTION);
    }

    @Test
    void unknownPaymentIsNotCreated() throws Exception {
        gateway.put(new GatewayIntent("pi_unknown", SUCCEEDED, 9_999, "USD"));

        send(event("evt_1", "pi_unknown")).andExpect(status().isAccepted());
        processor.processPending();

        assertThat(onlyEvent().getState()).isEqualTo(WebhookEventState.UNMATCHED);
        assertThat(payments.count()).isZero();
    }

    // helpers

    private ResultActions send(String json) throws Exception {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        String signature = SignatureVerifier.sign(SECRET, clock.instant().getEpochSecond(), body);
        return mvc.perform(post("/webhooks/payments").header(WebhookController.SIGNATURE_HEADER, signature).content(body));
    }

    private static String event(String eventId, String intentId) {
        return """
                {"id":"%s","type":"payment_intent.succeeded","data":{"id":"%s","status":"succeeded"}}"""
                .formatted(eventId, intentId);
    }

    private WebhookEvent onlyEvent() {
        assertThat(events.count()).isEqualTo(1);
        return events.findAll().get(0);
    }

    private Object statusOf(Payment payment) {
        return payments.findById(payment.getId()).orElseThrow().getStatus();
    }
}
