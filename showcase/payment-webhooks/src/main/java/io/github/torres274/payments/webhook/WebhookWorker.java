package io.github.torres274.payments.webhook;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Runs the processor every few seconds. Disabled in tests, which call the processor directly. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "payments.webhooks.worker-enabled", havingValue = "true", matchIfMissing = true)
class WebhookWorker {

    private final WebhookProcessor processor;

    WebhookWorker(WebhookProcessor processor) {
        this.processor = processor;
    }

    @Scheduled(fixedDelay = 5000)
    void run() {
        processor.processPending();
    }
}
