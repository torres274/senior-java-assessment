package io.github.torres274.payments.webhook;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Checks the header {@code Webhook-Signature: t=<unix seconds>,v1=<hex>}.
 * {@code v1} is HMAC-SHA256 of {@code t + "." + body}, computed with the shared secret.
 *
 * - The body is checked as raw bytes, before parsing JSON.
 * - The timestamp is part of what is signed, and it must be recent, so an old request cannot be replayed.
 * - MessageDigest.isEqual compares in constant time.
 */
public class SignatureVerifier {

    private final byte[] secret;
    private final Duration tolerance;

    public SignatureVerifier(String secret, Duration tolerance) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Webhook signing secret is not configured");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.tolerance = tolerance;
    }

    public boolean verify(String header, byte[] body, Instant now) {
        if (header == null || body == null) {
            return false;
        }
        String timestamp = null;
        String signature = null;
        for (String part : header.split(",")) {
            String[] keyValue = part.trim().split("=", 2);
            if (keyValue.length != 2) {
                return false;
            }
            if (keyValue[0].equals("t")) {
                timestamp = keyValue[1];
            } else if (keyValue[0].equals("v1")) {
                signature = keyValue[1];
            }
        }
        if (timestamp == null || signature == null) {
            return false;
        }

        long signedAt;
        try {
            signedAt = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            return false;
        }
        if (Math.abs(now.getEpochSecond() - signedAt) > tolerance.toSeconds()) {
            return false;
        }

        byte[] expected = hmac(secret, timestamp, body);
        byte[] received;
        try {
            received = HexFormat.of().parseHex(signature);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(expected, received);
    }

    /** Builds a valid header. Used by the tests to act as the payment provider. */
    public static String sign(String secret, long timestamp, byte[] body) {
        byte[] mac = hmac(secret.getBytes(StandardCharsets.UTF_8), String.valueOf(timestamp), body);
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(mac);
    }

    private static byte[] hmac(byte[] key, String timestamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
            return mac.doFinal(body);
        } catch (Exception e) {
            throw new IllegalStateException("Could not compute HMAC", e);
        }
    }
}
