package com.ho.hoecommerce.admin.api;

import com.ho.hoecommerce.admin.api.dto.AdminUserListResponse;
import com.ho.hoecommerce.admin.api.dto.AdminUserSummary;
import com.ho.hoecommerce.admin.api.dto.RoleListResponse;
import com.ho.hoecommerce.admin.api.dto.UpdateUserRolesRequest;
import com.ho.hoecommerce.admin.service.AdminRbacService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminRbacController {
    private final AdminRbacService adminRbacService;

    public AdminRbacController(AdminRbacService adminRbacService) {
        this.adminRbacService = adminRbacService;
    }

    @GetMapping("/roles")
    public RoleListResponse listRoles() {
        return adminRbacService.listRoles();
    }

    @GetMapping("/users")
    public AdminUserListResponse listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false, name = "q") String q
    ) {
        return adminRbacService.listUsers(page, size, q);
    }

    @PutMapping("/users/{id}/roles")
    public AdminUserSummary updateRoles(@PathVariable long id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return adminRbacService.updateUserRoles(id, request);
    }
}

