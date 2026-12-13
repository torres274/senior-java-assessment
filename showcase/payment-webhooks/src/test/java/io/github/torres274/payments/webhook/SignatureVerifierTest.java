package io.github.torres274.payments.webhook;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class SignatureVerifierTest {

    private static final String SECRET = "test-secret";
    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final byte[] BODY = "{\"id\":\"evt_1\"}".getBytes(StandardCharsets.UTF_8);

    private final SignatureVerifier verifier = new SignatureVerifier(SECRET, Duration.ofMinutes(5));

    @Test
    void acceptsAValidSignature() {
        String header = SignatureVerifier.sign(SECRET, NOW.getEpochSecond(), BODY);
        assertThat(verifier.verify(header, BODY, NOW)).isTrue();
    }

    @Test
    void rejectsAChangedBody() {
        String header = SignatureVerifier.sign(SECRET, NOW.getEpochSecond(), BODY);
        byte[] changed = "{\"id\":\"evt_2\"}".getBytes(StandardCharsets.UTF_8);
        assertThat(verifier.verify(header, changed, NOW)).isFalse();
    }

    @Test
    void rejectsTheWrongSecret() {
        String header = SignatureVerifier.sign("other-secret", NOW.getEpochSecond(), BODY);
        assertThat(verifier.verify(header, BODY, NOW)).isFalse();
    }

    @Test
    void rejectsAnOldRequest() {
        String tenMinutesAgo = SignatureVerifier.sign(SECRET, NOW.minusSeconds(600).getEpochSecond(), BODY);
        assertThat(verifier.verify(tenMinutesAgo, BODY, NOW)).isFalse();
    }

    @Test
    void rejectsMissingOrBrokenHeaders() {
        assertThat(verifier.verify(null, BODY, NOW)).isFalse();
        assertThat(verifier.verify("", BODY, NOW)).isFalse();
        assertThat(verifier.verify("t=abc,v1=123", BODY, NOW)).isFalse();
        assertThat(verifier.verify("t=" + NOW.getEpochSecond(), BODY, NOW)).isFalse();
    }
}
