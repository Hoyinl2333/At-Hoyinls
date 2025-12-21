package com.ho.hoecommerce.admin.api;

import com.ho.hoecommerce.shipment.api.dto.AdminShipRequest;
import com.ho.hoecommerce.shipment.api.dto.ShipmentResponse;
import com.ho.hoecommerce.shipment.service.ShipmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminShipmentController {
    private final ShipmentService shipmentService;

    public AdminShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @PostMapping("/orders/{orderNo}/ship")
    public ResponseEntity<ShipmentResponse> ship(@PathVariable String orderNo, @RequestBody(required = false) AdminShipRequest request) {
        ShipmentService.ShipResult result = shipmentService.adminShip(orderNo, request);
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.shipment());
        }
        return ResponseEntity.ok(result.shipment());
    }
}
