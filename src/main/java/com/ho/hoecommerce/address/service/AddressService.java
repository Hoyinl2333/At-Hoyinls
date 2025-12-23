package com.ho.hoecommerce.address.service;

import com.ho.hoecommerce.address.api.dto.AddressListResponse;
import com.ho.hoecommerce.address.api.dto.AddressRequest;
import com.ho.hoecommerce.address.api.dto.AddressResponse;
import com.ho.hoecommerce.address.entity.AddressEntity;
import com.ho.hoecommerce.address.repo.AddressRepository;
import com.ho.hoecommerce.common.exception.ForbiddenException;
import com.ho.hoecommerce.common.exception.NotFoundException;
import com.ho.hoecommerce.common.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddressService {
    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public AddressListResponse list(CurrentUser user) {
        List<AddressResponse> items = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(user.id()).stream()
                .map(AddressService::toResponse)
                .toList();
        return new AddressListResponse(items);
    }

    @Transactional
    public AddressResponse create(CurrentUser user, AddressRequest request) {
        boolean shouldDefault = Boolean.TRUE.equals(request.isDefault()) || addressRepository.countByUserId(user.id()) == 0;

        AddressEntity entity = new AddressEntity();
        entity.setUserId(user.id());
        apply(entity, request);
        entity.setDefault(shouldDefault);
        AddressEntity saved = addressRepository.save(entity);

        if (shouldDefault) {
            addressRepository.clearDefaultExcept(user.id(), saved.getId());
        }
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse update(CurrentUser user, long id, AddressRequest request) {
        AddressEntity entity = addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("address not found"));
        if (entity.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        apply(entity, request);
        if (Boolean.TRUE.equals(request.isDefault())) {
            entity.setDefault(true);
        }
        AddressEntity saved = addressRepository.save(entity);

        if (saved.isDefault()) {
            addressRepository.clearDefaultExcept(user.id(), saved.getId());
        } else {
            ensureAnyDefault(user.id());
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(CurrentUser user, long id) {
        AddressEntity entity = addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("address not found"));
        if (entity.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        boolean wasDefault = entity.isDefault();
        addressRepository.delete(entity);
        if (wasDefault) {
            ensureAnyDefault(user.id());
        }
    }

    @Transactional
    public void setDefault(CurrentUser user, long id) {
        AddressEntity entity = addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("address not found"));
        if (entity.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        if (entity.isDefault()) {
            return;
        }
        entity.setDefault(true);
        AddressEntity saved = addressRepository.save(entity);
        addressRepository.clearDefaultExcept(user.id(), saved.getId());
    }

    private void ensureAnyDefault(long userId) {
        if (!addressRepository.existsByUserIdAndIsDefaultTrue(userId)) {
            AddressEntity first = addressRepository.findFirstByUserIdOrderByIdAsc(userId).orElse(null);
            if (first != null) {
                first.setDefault(true);
                AddressEntity saved = addressRepository.save(first);
                addressRepository.clearDefaultExcept(userId, saved.getId());
            }
        }
    }

    private static void apply(AddressEntity entity, AddressRequest request) {
        entity.setReceiverName(request.receiverName());
        entity.setReceiverPhone(request.receiverPhone());
        entity.setProvince(request.province());
        entity.setCity(request.city());
        entity.setDistrict(request.district());
        entity.setDetail(request.detail());
        entity.setPostalCode(request.postalCode());
    }

    private static AddressResponse toResponse(AddressEntity entity) {
        return new AddressResponse(
                entity.getId(),
                entity.getReceiverName(),
                entity.getReceiverPhone(),
                entity.getProvince(),
                entity.getCity(),
                entity.getDistrict(),
                entity.getDetail(),
                entity.getPostalCode(),
                entity.isDefault()
        );
    }
}

