package io.github.torres274.payments.webhook;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebhookController {

    static final String SIGNATURE_HEADER = "Webhook-Signature";

    private final WebhookReceiver receiver;

    public WebhookController(WebhookReceiver receiver) {
        this.receiver = receiver;
    }

    /** The body is read as raw bytes because the signature is calculated over the exact bytes that were sent. */
    @PostMapping("/webhooks/payments")
    public ResponseEntity<Void> receive(@RequestHeader(value = SIGNATURE_HEADER, required = false) String signature,
                                        @RequestBody(required = false) byte[] body) {
        HttpStatus status = switch (receiver.receive(signature, body)) {
            case ACCEPTED -> HttpStatus.ACCEPTED;
            case DUPLICATE, IGNORED -> HttpStatus.OK;
            case REJECTED -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).build();
    }
}
