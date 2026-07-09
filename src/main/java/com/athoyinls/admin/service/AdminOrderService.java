package com.athoyinls.admin.service;

import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.order.api.dto.OrderSummary;
import com.athoyinls.order.api.dto.PageOrderSummary;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminOrderService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public AdminOrderService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageOrderSummary list(int page, int size, OrderStatus status, String orderNo, String userEmail, LocalDate from, LocalDate to) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);

        Specification<OrderEntity> spec = (root, query, cb) -> cb.conjunction();
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (orderNo != null && !orderNo.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("orderNo"), orderNo));
        }
        if (userEmail != null && !userEmail.isBlank()) {
            Optional<UserEntity> user = userRepository.findByEmail(userEmail);
            if (user.isEmpty()) {
                return new PageOrderSummary(java.util.List.of(), safePage, safeSize, 0);
            }
            long userId = user.get().getId();
            spec = spec.and((root, query, cb) -> cb.equal(root.get("userId"), userId));
        }
        if (from != null) {
            Instant start = from.atStartOfDay(ZONE).toInstant();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), start));
        }
        if (to != null) {
            Instant endExclusive = to.plusDays(1).atStartOfDay(ZONE).toInstant();
            spec = spec.and((root, query, cb) -> cb.lessThan(root.get("createdAt"), endExclusive));
        }

        Page<OrderEntity> orders = orderRepository.findAll(spec, pageable);
        return new PageOrderSummary(
                orders.getContent().stream().map(AdminOrderService::toSummary).toList(),
                safePage,
                safeSize,
                orders.getTotalElements()
        );
    }

    private static OrderSummary toSummary(OrderEntity order) {
        return new OrderSummary(
                order.getOrderNo(),
                order.getStatus(),
                order.getPayAmount(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCanceledAt()
        );
    }
}
