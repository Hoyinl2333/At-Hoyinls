package com.ho.hoecommerce.notification.service;

import com.ho.hoecommerce.config.OutboxProperties;
import com.ho.hoecommerce.notification.entity.EmailOutboxEntity;
import com.ho.hoecommerce.notification.model.EmailOutboxStatus;
import com.ho.hoecommerce.notification.repo.EmailOutboxRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailOutboxProcessor {
    private static final Logger log = LoggerFactory.getLogger(EmailOutboxProcessor.class);

    private final EmailOutboxRepository emailOutboxRepository;
    private final JavaMailSender mailSender;
    private final OutboxProperties outboxProperties;

    public EmailOutboxProcessor(
            EmailOutboxRepository emailOutboxRepository,
            JavaMailSender mailSender,
            OutboxProperties outboxProperties
    ) {
        this.emailOutboxRepository = emailOutboxRepository;
        this.mailSender = mailSender;
        this.outboxProperties = outboxProperties;
    }

    @Transactional
    public void processOne(long outboxId) {
        Optional<EmailOutboxEntity> optional = emailOutboxRepository.findById(outboxId);
        if (optional.isEmpty()) {
            return;
        }

        EmailOutboxEntity entity = optional.get();
        if (entity.getStatus() != EmailOutboxStatus.PENDING) {
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("noreply@hoe.com");
            message.setTo(entity.getToEmail());
            message.setSubject(entity.getSubject());
            message.setText(entity.getPayloadJson() == null ? "" : entity.getPayloadJson());
            mailSender.send(message);

            entity.setStatus(EmailOutboxStatus.SENT);
            entity.setLastError(null);
            emailOutboxRepository.save(entity);
        } catch (Exception ex) {
            int nextRetry = entity.getRetryCount() + 1;
            entity.setRetryCount(nextRetry);
            entity.setLastError(ex.getMessage());
            if (nextRetry >= outboxProperties.maxRetries()) {
                entity.setStatus(EmailOutboxStatus.FAILED);
            }
            emailOutboxRepository.save(entity);
            log.warn("outbox send failed id={}, retry={}", entity.getId(), nextRetry, ex);
        }
    }
}

