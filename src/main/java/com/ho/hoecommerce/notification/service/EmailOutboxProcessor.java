package com.ho.hoecommerce.notification.service;

import com.ho.hoecommerce.config.OutboxProperties;
import com.ho.hoecommerce.config.MailFromProperties;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import com.ho.hoecommerce.notification.entity.EmailOutboxEntity;
import com.ho.hoecommerce.notification.model.EmailOutboxStatus;
import com.ho.hoecommerce.notification.repo.EmailOutboxRepository;
import com.ho.hoecommerce.notification.template.EmailTemplateRenderer;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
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
    private final MailFromProperties mailFromProperties;
    private final EmailTemplateRenderer emailTemplateRenderer;

    public EmailOutboxProcessor(
            EmailOutboxRepository emailOutboxRepository,
            JavaMailSender mailSender,
            OutboxProperties outboxProperties,
            MailFromProperties mailFromProperties,
            EmailTemplateRenderer emailTemplateRenderer
    ) {
        this.emailOutboxRepository = emailOutboxRepository;
        this.mailSender = mailSender;
        this.outboxProperties = outboxProperties;
        this.mailFromProperties = mailFromProperties;
        this.emailTemplateRenderer = emailTemplateRenderer;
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

        String traceId = TraceIdContext.currentTraceIdOrNull();
        boolean createdTraceId = false;
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
            MDC.put(TraceIdContext.MDC_KEY, traceId);
            createdTraceId = true;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            String from = mailFromProperties.from();
            if (from != null && !from.isBlank()) {
                message.setFrom(from);
            }
            message.setTo(entity.getToEmail());
            message.setSubject(entity.getSubject());
            message.setText(emailTemplateRenderer.render(entity.getTemplate(), entity.getPayloadJson()));
            mailSender.send(message);

            entity.setStatus(EmailOutboxStatus.SENT);
            entity.setLastError(null);
            emailOutboxRepository.save(entity);
            log.info(
                    "outbox sent id={}, bizType={}, bizId={}, traceId={}",
                    entity.getId(),
                    entity.getBizType(),
                    entity.getBizId(),
                    traceId
            );
        } catch (Exception ex) {
            int nextRetry = entity.getRetryCount() + 1;
            entity.setRetryCount(nextRetry);
            entity.setLastError(ex.getMessage());
            if (nextRetry >= outboxProperties.maxRetries()) {
                entity.setStatus(EmailOutboxStatus.FAILED);
            }
            emailOutboxRepository.save(entity);
            log.warn(
                    "outbox send failed id={}, bizType={}, bizId={}, retry={}, traceId={}",
                    entity.getId(),
                    entity.getBizType(),
                    entity.getBizId(),
                    nextRetry,
                    traceId,
                    ex
            );
        } finally {
            if (createdTraceId) {
                MDC.remove(TraceIdContext.MDC_KEY);
            }
        }
    }
}
