package com.ho.hoecommerce.address.api;

import com.ho.hoecommerce.address.api.dto.AddressListResponse;
import com.ho.hoecommerce.address.api.dto.AddressRequest;
import com.ho.hoecommerce.address.api.dto.AddressResponse;
import com.ho.hoecommerce.address.service.AddressService;
import com.ho.hoecommerce.common.api.ApiResponse;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AddressController {
    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping("/addresses")
    public AddressListResponse list(@AuthenticationPrincipal Jwt jwt) {
        return addressService.list(CurrentUser.from(jwt));
    }

    @PostMapping("/addresses")
    public ResponseEntity<AddressResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddressRequest request) {
        AddressResponse created = addressService.create(CurrentUser.from(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/addresses/{id}")
    public AddressResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody AddressRequest request) {
        return addressService.update(CurrentUser.from(jwt), id, request);
    }

    @DeleteMapping("/addresses/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        addressService.delete(CurrentUser.from(jwt), id);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }

    @PostMapping("/addresses/{id}/default")
    public ApiResponse<Void> setDefault(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        addressService.setDefault(CurrentUser.from(jwt), id);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }
}

