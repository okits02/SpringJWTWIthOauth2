package com.okits02.SpringJWTWithOauth2.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.ApiResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.RolePermissionRequest;
import com.okits02.SpringJWTWithOauth2.service.RoleService;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoleController {
    RoleService roleService;

    @PreAuthorize("hasAuthority('ALL')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<RoleDTO> createRole(@RequestBody @Valid RoleDTO request) {
        return ApiResponse.<RoleDTO>builder()
                .code(HttpStatus.CREATED.value())
                .result(roleService.createRole(request))
                .build();
    }

    @PreAuthorize("hasAuthority('ALL')")
    @PutMapping("/{roleName}")
    ApiResponse<RoleDTO> updateRole(@PathVariable String roleName, @RequestBody @Valid RoleDTO request) {
        return ApiResponse.<RoleDTO>builder()
                .result(roleService.updateRole(roleName, request))
                .build();
    }

    @PreAuthorize("hasAuthority('ALL')")
    @DeleteMapping("/{roleName}")
    ApiResponse<Void> deactivateRole(@PathVariable String roleName) {
        roleService.deactivateRole(roleName);
        return ApiResponse.<Void>builder().message("Role deleted successfully").build();
    }

    @PreAuthorize("hasAuthority('ALL')")
    @GetMapping("/{roleName}")
    ApiResponse<RoleDTO> getRoleById(@PathVariable String roleName) {
        return ApiResponse.<RoleDTO>builder()
                .result(roleService.getRoleById(roleName))
                .build();
    }

    @PreAuthorize("hasAuthority('ALL')")
    @GetMapping
    ApiResponse<List<RoleDTO>> getAllRoles() {
        return ApiResponse.<List<RoleDTO>>builder()
                .result(roleService.getAllRoles())
                .build();
    }

    @PreAuthorize("hasAuthority('ALL')")
    @PostMapping("/{roleName}/permissions")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<RoleDTO> addPermissionToRole(
            @PathVariable String roleName, @RequestBody @Valid RolePermissionRequest request) {
        return ApiResponse.<RoleDTO>builder()
                .code(HttpStatus.CREATED.value())
                .result(roleService.addPermissionToRole(roleName, request.getPermissionName()))
                .build();
    }

    /**
     * Go mot permission khoi role.
     *
     * <p>{@code RoleService.removePermissionFromRole} da ton tai nhung truoc day
     * khong co endpoint nao goi den - chi them duoc, khong go duoc.
     */
    @PreAuthorize("hasAuthority('ALL')")
    @DeleteMapping("/{roleName}/permissions/{permissionName}")
    ApiResponse<RoleDTO> removePermissionFromRole(@PathVariable String roleName, @PathVariable String permissionName) {
        return ApiResponse.<RoleDTO>builder()
                .result(roleService.removePermissionFromRole(roleName, permissionName))
                .build();
    }
}
