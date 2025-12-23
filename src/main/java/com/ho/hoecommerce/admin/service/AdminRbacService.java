package com.ho.hoecommerce.admin.service;

import com.ho.hoecommerce.admin.api.dto.AdminUserListResponse;
import com.ho.hoecommerce.admin.api.dto.AdminUserSummary;
import com.ho.hoecommerce.admin.api.dto.RoleListResponse;
import com.ho.hoecommerce.admin.api.dto.UpdateUserRolesRequest;
import com.ho.hoecommerce.auth.entity.RoleEntity;
import com.ho.hoecommerce.auth.entity.UserEntity;
import com.ho.hoecommerce.auth.model.RoleCodes;
import com.ho.hoecommerce.auth.repo.RoleRepository;
import com.ho.hoecommerce.auth.repo.UserRepository;
import com.ho.hoecommerce.common.exception.BadRequestException;
import com.ho.hoecommerce.common.exception.NotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminRbacService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public AdminRbacService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    public RoleListResponse listRoles() {
        List<String> items = RoleCodes.ALL.stream().sorted().toList();
        return new RoleListResponse(items);
    }

    @Transactional(readOnly = true)
    public AdminUserListResponse listUsers(int page, int size, String q) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);

        Page<UserEntity> users = (q == null || q.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.findByEmailContainingIgnoreCase(q.trim(), pageable);

        List<AdminUserSummary> items = users.getContent().stream()
                .map(AdminRbacService::toSummary)
                .toList();
        return new AdminUserListResponse(items);
    }

    @Transactional
    public AdminUserSummary updateUserRoles(long userId, UpdateUserRolesRequest request) {
        if (request.roles() == null || request.roles().isEmpty()) {
            throw new BadRequestException("roles required");
        }
        Set<String> requested = request.roles().stream()
                .filter(r -> r != null && !r.isBlank())
                .map(String::trim)
                .collect(Collectors.toSet());
        if (requested.isEmpty()) {
            throw new BadRequestException("roles required");
        }
        if (!RoleCodes.ALL.containsAll(requested)) {
            throw new BadRequestException("roles invalid");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("user not found"));

        Set<RoleEntity> roles = requested.stream()
                .map(this::ensureRole)
                .collect(Collectors.toSet());

        user.getRoles().clear();
        user.getRoles().addAll(roles);
        UserEntity saved = userRepository.save(user);
        return toSummary(saved);
    }

    private RoleEntity ensureRole(String code) {
        return roleRepository.findByCode(code).orElseGet(() -> {
            try {
                RoleEntity role = new RoleEntity();
                role.setCode(code);
                return roleRepository.save(role);
            } catch (DataIntegrityViolationException ex) {
                return roleRepository.findByCode(code).orElseThrow(() -> ex);
            }
        });
    }

    private static AdminUserSummary toSummary(UserEntity user) {
        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getCode)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        return new AdminUserSummary(user.getId(), user.getEmail(), roles);
    }
}

