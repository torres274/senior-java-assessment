package io.github.torres274.payments.webhook;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    boolean existsByEventId(String eventId);

    List<WebhookEvent> findTop20ByStateAndNextAttemptAtLessThanEqualOrderByNextAttemptAt(
            WebhookEventState state, Instant now);
}
