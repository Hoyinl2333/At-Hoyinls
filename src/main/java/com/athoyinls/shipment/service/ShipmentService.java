package com.athoyinls.shipment.service;

import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.common.api.ErrorCode;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.exception.ForbiddenException;
import com.athoyinls.common.exception.NotFoundException;
import com.athoyinls.common.id.NoGenerator;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.notification.service.EmailOutboxService;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.shipment.api.dto.AdminShipRequest;
import com.athoyinls.shipment.api.dto.ShipmentResponse;
import com.athoyinls.shipment.entity.ShipmentEntity;
import com.athoyinls.shipment.model.ShipmentStatus;
import com.athoyinls.shipment.repo.ShipmentRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShipmentService {
    public record ShipResult(boolean created, ShipmentResponse shipment) {
    }

    private final OrderRepository orderRepository;
    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;
    private final EmailOutboxService emailOutboxService;

    public ShipmentService(
            OrderRepository orderRepository,
            ShipmentRepository shipmentRepository,
            UserRepository userRepository,
            EmailOutboxService emailOutboxService
    ) {
        this.orderRepository = orderRepository;
        this.shipmentRepository = shipmentRepository;
        this.userRepository = userRepository;
        this.emailOutboxService = emailOutboxService;
    }

    @Transactional
    public ShipResult adminShip(String orderNo, AdminShipRequest request) {
        OrderEntity order = orderRepository.findByOrderNoForUpdate(orderNo)
                .orElseThrow(() -> new NotFoundException("order not found"));

        ShipmentEntity existing = shipmentRepository.findByOrderId(order.getId()).orElse(null);
        if (existing != null) {
            return new ShipResult(false, toResponse(orderNo, existing));
        }
        if (order.getStatus() != OrderStatus.PAID) {
            throw new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid");
        }

        try {
            ShipmentEntity entity = new ShipmentEntity();
            entity.setShipmentNo(NoGenerator.shipmentNo());
            entity.setOrderId(order.getId());
            entity.setStatus(ShipmentStatus.SHIPPED);
            entity.setCarrier(request == null ? null : request.carrier());
            String trackingNo = (request == null ? null : request.trackingNo());
            entity.setTrackingNo(trackingNo == null || trackingNo.isBlank() ? NoGenerator.trackingNo() : trackingNo);
            ShipmentEntity saved = shipmentRepository.save(entity);

            order.setStatus(OrderStatus.SHIPPED);
            order.setShippedAt(Instant.now());
            orderRepository.save(order);

            enqueueShipmentMail(order, saved);

            return new ShipResult(true, toResponse(orderNo, saved));
        } catch (DataIntegrityViolationException ex) {
            ShipmentEntity byOrder = shipmentRepository.findByOrderId(order.getId()).orElse(null);
            if (byOrder == null) {
                throw ex;
            }
            return new ShipResult(false, toResponse(orderNo, byOrder));
        }
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getMyShipment(CurrentUser user, String orderNo) {
        OrderEntity order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        ShipmentEntity shipment = shipmentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new NotFoundException("shipment not found"));
        return toResponse(orderNo, shipment);
    }

    private void enqueueShipmentMail(OrderEntity order, ShipmentEntity shipment) {
        UserEntity user = userRepository.findById(order.getUserId())
                .orElseThrow(() -> new NotFoundException("user not found"));
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderNo", order.getOrderNo());
        payload.put("trackingNo", shipment.getTrackingNo());
        if (shipment.getCarrier() != null && !shipment.getCarrier().isBlank()) {
            payload.put("carrier", shipment.getCarrier());
        }
        emailOutboxService.enqueue(
                "ORDER_SHIPPED",
                order.getOrderNo(),
                user.getEmail(),
                "已发货",
                "order_shipped",
                payload
        );
    }

    private static ShipmentResponse toResponse(String orderNo, ShipmentEntity shipment) {
        return new ShipmentResponse(orderNo, shipment.getStatus(), shipment.getCarrier(), shipment.getTrackingNo());
    }
}
