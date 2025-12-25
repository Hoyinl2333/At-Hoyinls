package com.ho.hoecommerce.notification.service;

import com.ho.hoecommerce.notification.entity.EmailOutboxEntity;
import com.ho.hoecommerce.notification.model.EmailOutboxStatus;
import com.ho.hoecommerce.notification.repo.EmailOutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailOutboxService {
    private final EmailOutboxRepository emailOutboxRepository;
    private final ObjectMapper objectMapper;

    public EmailOutboxService(EmailOutboxRepository emailOutboxRepository, ObjectMapper objectMapper) {
        this.emailOutboxRepository = emailOutboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void enqueue(String bizType, String bizId, String toEmail, String subject, String template, String payloadJson) {
        EmailOutboxEntity entity = new EmailOutboxEntity();
        entity.setBizType(bizType);
        entity.setBizId(bizId);
        entity.setToEmail(toEmail);
        entity.setSubject(subject);
        entity.setTemplate(template);
        entity.setPayloadJson(payloadJson);
        entity.setStatus(EmailOutboxStatus.PENDING);
        entity.setRetryCount(0);

        try {
            emailOutboxRepository.save(entity);
        } catch (DataIntegrityViolationException ignored) {
            // unique(biz_type, biz_id, subject) => treat as idempotent enqueue
        }
    }

    @Transactional
    public void enqueue(String bizType, String bizId, String toEmail, String subject, String template, Object payload) {
        String payloadJson = null;
        if (payload != null) {
            try {
                payloadJson = objectMapper.writeValueAsString(payload);
            } catch (JsonProcessingException ignored) {
                payloadJson = null;
            }
        }
        enqueue(bizType, bizId, toEmail, subject, template, payloadJson);
    }
}
