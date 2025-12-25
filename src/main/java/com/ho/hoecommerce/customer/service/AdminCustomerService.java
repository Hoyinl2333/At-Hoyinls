package com.ho.hoecommerce.customer.service;

import com.ho.hoecommerce.auth.entity.UserEntity;
import com.ho.hoecommerce.auth.repo.UserRepository;
import com.ho.hoecommerce.common.exception.NotFoundException;
import com.ho.hoecommerce.common.paging.PageableFactory;
import com.ho.hoecommerce.customer.api.dto.CustomerDetail;
import com.ho.hoecommerce.customer.api.dto.CustomerEventDto;
import com.ho.hoecommerce.customer.api.dto.CustomerSummary;
import com.ho.hoecommerce.customer.api.dto.PageCustomerEvent;
import com.ho.hoecommerce.customer.api.dto.PageCustomerSummary;
import com.ho.hoecommerce.customer.entity.CustomerEventEntity;
import com.ho.hoecommerce.customer.model.CustomerEventType;
import com.ho.hoecommerce.customer.repo.CustomerEventRepository;
import com.ho.hoecommerce.order.repo.OrderRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminCustomerService {
    private static final Map<String, String> CUSTOMER_SORT_FIELDS = Map.of(
            "id", "id",
            "createdAt", "createdAt"
    );

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final CustomerEventRepository customerEventRepository;

    public AdminCustomerService(
            UserRepository userRepository,
            OrderRepository orderRepository,
            CustomerEventRepository customerEventRepository
    ) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.customerEventRepository = customerEventRepository;
    }

    @Transactional(readOnly = true)
    public PageCustomerSummary list(int page, int size, String q, String sort) {
        Pageable pageable = PageableFactory.of(page, size, sort, CUSTOMER_SORT_FIELDS);
        Page<UserEntity> users = (q == null || q.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.findByEmailContainingIgnoreCase(q, pageable);

        List<Long> userIds = users.getContent().stream().map(UserEntity::getId).toList();
        Map<Long, Instant> lastActiveMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            customerEventRepository.findLastActiveAtByUserIds(userIds).forEach(p -> lastActiveMap.put(p.getUserId(), p.getLastActiveAt()));
        }

        List<CustomerSummary> items = users.getContent().stream()
                .map(u -> new CustomerSummary(
                        u.getId(),
                        u.getEmail(),
                        u.getRoles().stream().map(r -> r.getCode()).sorted().toList(),
                        lastActiveMap.get(u.getId())
                ))
                .toList();
        return new PageCustomerSummary(items, page, size, users.getTotalElements());
    }

    @Transactional(readOnly = true)
    public CustomerDetail get(long id) {
        UserEntity user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("user not found"));
        long orderCount = orderRepository.countByUserId(id);
        Instant lastActiveAt = customerEventRepository.findLastActiveAtByUserId(id);
        return new CustomerDetail(
                user.getId(),
                user.getEmail(),
                user.getRoles().stream().map(r -> r.getCode()).sorted().toList(),
                orderCount,
                lastActiveAt
        );
    }

    @Transactional(readOnly = true)
    public PageCustomerEvent events(long userId, int page, int size, CustomerEventType type, Instant from, Instant to) {
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        Pageable pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 200), sort);

        Specification<CustomerEventEntity> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (type != null) {
                predicates.add(cb.equal(root.get("eventType"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<CustomerEventEntity> p = customerEventRepository.findAll(spec, pageable);
        List<CustomerEventDto> items = p.getContent().stream()
                .map(e -> new CustomerEventDto(
                        e.getId(),
                        e.getEventType(),
                        e.getCreatedAt(),
                        e.getProductId(),
                        e.getOrderNo(),
                        e.getPaymentNo(),
                        e.getQuantity()
                ))
                .toList();
        return new PageCustomerEvent(items, page, size, p.getTotalElements());
    }
}

