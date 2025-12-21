package com.ho.hoecommerce.notification.repo;

import com.ho.hoecommerce.notification.entity.EmailOutboxEntity;
import com.ho.hoecommerce.notification.model.EmailOutboxStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOutboxRepository extends JpaRepository<EmailOutboxEntity, Long> {
    Page<EmailOutboxEntity> findByStatusOrderByCreatedAtAsc(EmailOutboxStatus status, Pageable pageable);
}

