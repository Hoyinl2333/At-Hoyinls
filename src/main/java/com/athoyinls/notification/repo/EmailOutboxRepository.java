package com.athoyinls.notification.repo;

import com.athoyinls.notification.entity.EmailOutboxEntity;
import com.athoyinls.notification.model.EmailOutboxStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOutboxRepository extends JpaRepository<EmailOutboxEntity, Long> {
    Page<EmailOutboxEntity> findByStatusOrderByCreatedAtAsc(EmailOutboxStatus status, Pageable pageable);
}

