package com.okits02.SpringJWTWithOauth2.mapper;

import org.springframework.stereotype.Component;

import com.okits02.SpringJWTWithOauth2.model.dto.PermissionDTO;
import com.okits02.SpringJWTWithOauth2.model.entity.Permission;

@Component
public class PermissionMapper {

    public PermissionDTO toPermissionDTO(Permission permission) {
        if (permission == null) return null;

        return PermissionDTO.builder()
                .name(permission.getName())
                .description(permission.getDescription())
                .build();
    }

    public Permission toPermission(PermissionDTO permissionDTO) {
        if (permissionDTO == null) return null;

        return Permission.builder()
                .name(trim(permissionDTO.getName()))
                .description(trim(permissionDTO.getDescription()))
                .build();
    }

    public void updatePermission(Permission permission, PermissionDTO permissionDTO) {
        if (permission == null || permissionDTO == null) return;

        if (permissionDTO.getDescription() != null) {
            permission.setDescription(trim(permissionDTO.getDescription()));
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
