# Payment Webhooks

A small Spring Boot service that receives webhooks from a payment provider and updates local payments.

## The project behind it

This code comes from **Flexi**, a mobile app I built for booking fitness and wellness classes in Costa Rica
(gyms, yoga, running groups, spas). Users find classes near them, book a spot and pay in the app. Centers
manage their classes, attendance and earnings from a web dashboard.

I built the whole product: the Spring Boot backend, the React Native mobile app and the Next.js web portal.

<p>
  <img src="docs/flexi-home.png" alt="Flexi home screen" width="260">
  &nbsp;&nbsp;
  <img src="docs/flexi-explore.png" alt="Flexi explore screen with map" width="260">
</p>

## What this module is for

When a user pays for a class, the payment provider processes the card and then notifies our backend with a
**webhook** (an HTTP request saying "this payment changed"). The backend must then confirm the booking, or
release the spot if the payment failed.

This is the most sensitive part of the app: a mistake here means a user is charged without a booking, or gets
a booking without paying. This module makes sure that only real, verified payments update a booking.

The Flexi codebase is private, so this is a simplified rewrite of that module, with generic names.

```bash
./mvnw test
```

Requires Java 17+. No database or Docker needed (it uses H2 in memory).

## How it works

```
Provider ──POST──▶ WebhookController ──▶ WebhookReceiver ──save──▶ webhook_events table
                                          1. check signature
                                          2. save the event (once)
                                          3. answer quickly

        every 5 s: WebhookProcessor ──▶ ask the gateway for the real payment status
                                    ──▶ PaymentReconciler updates the payment
```

## Main ideas

1. **Check the signature.** The provider signs each request with a shared secret (HMAC-SHA256). The signature
   includes a timestamp, and requests older than 5 minutes are rejected, so an old request can't be re-sent.
2. **Save each event only once.** Providers send the same event more than once. The `eventId` column is unique, so
   duplicates are ignored.
3. **Don't trust the payload.** The webhook only says "something changed". The processor asks the gateway for the
   real status, and checks that the amount and currency match before updating the payment.
4. **Answer fast, work later.** The endpoint only saves the event. A background job does the gateway call, so if
   the gateway is slow or down, the event is retried later instead of lost.
5. **Final states don't change.** A payment that `SUCCEEDED`, `FAILED` or was `CANCELED` can't move again. If the
   gateway says otherwise, the event is marked `FAILED` for a person to review.

## Tests

- `SignatureVerifierTest`: valid signature, changed body, wrong secret, old request, broken header
- `PaymentTest`: status changes and final states
- `WebhookFlowIntegrationTest`: full flow through HTTP and the database, with a fake gateway:
  valid webhook, untrusted payload, duplicate event, bad signature, gateway down, wrong amount, unknown payment
