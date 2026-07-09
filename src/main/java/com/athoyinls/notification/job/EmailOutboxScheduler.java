package com.athoyinls.notification.job;

import com.athoyinls.config.OutboxProperties;
import com.athoyinls.notification.entity.EmailOutboxEntity;
import com.athoyinls.notification.model.EmailOutboxStatus;
import com.athoyinls.notification.repo.EmailOutboxRepository;
import com.athoyinls.notification.service.EmailOutboxProcessor;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EmailOutboxScheduler {
    private final OutboxProperties outboxProperties;
    private final EmailOutboxRepository emailOutboxRepository;
    private final EmailOutboxProcessor processor;

    public EmailOutboxScheduler(
            OutboxProperties outboxProperties,
            EmailOutboxRepository emailOutboxRepository,
            EmailOutboxProcessor processor
    ) {
        this.outboxProperties = outboxProperties;
        this.emailOutboxRepository = emailOutboxRepository;
        this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay-ms:5000}")
    public void tick() {
        if (!outboxProperties.enabled()) {
            return;
        }

        List<EmailOutboxEntity> batch = emailOutboxRepository
                .findByStatusOrderByCreatedAtAsc(EmailOutboxStatus.PENDING, PageRequest.of(0, outboxProperties.batchSize()))
                .getContent();

        for (EmailOutboxEntity entity : batch) {
            processor.processOne(entity.getId());
        }
    }
}

