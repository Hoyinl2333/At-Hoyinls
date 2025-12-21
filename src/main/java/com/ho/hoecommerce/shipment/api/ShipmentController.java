package com.ho.hoecommerce.shipment.api;

import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.shipment.api.dto.ShipmentResponse;
import com.ho.hoecommerce.shipment.service.ShipmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ShipmentController {
    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @GetMapping("/shipments/{orderNo}")
    public ShipmentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        return shipmentService.getMyShipment(CurrentUser.from(jwt), orderNo);
    }
}

