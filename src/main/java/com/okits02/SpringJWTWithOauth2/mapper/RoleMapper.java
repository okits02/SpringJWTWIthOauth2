package com.okits02.SpringJWTWithOauth2.mapper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.okits02.SpringJWTWithOauth2.model.dto.PermissionDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.model.entity.Role;

@Component
public class RoleMapper {

    public RoleDTO toRoleDTO(Role role) {
        if (role == null) return null;

        return RoleDTO.builder()
                .name(role.getName())
                .description(role.getDescription())
                .permissions(toPermissionDTOs(role))
                .build();
    }

    public Role fromRoleDTO(RoleDTO roleDTO) {
        if (roleDTO == null) return null;

        return Role.builder()
                .name(trim(roleDTO.getName()))
                .description(trim(roleDTO.getDescription()))
                .build();
    }

    public void updateRole(Role role, RoleDTO roleDTO) {
        if (role == null || roleDTO == null) return;

        if (roleDTO.getDescription() != null) {
            role.setDescription(trim(roleDTO.getDescription()));
        }
    }

    private Set<PermissionDTO> toPermissionDTOs(Role role) {
        if (role.getPermissions() == null || role.getPermissions().isEmpty()) {
            return new LinkedHashSet<>();
        }
        return role.getPermissions().stream()
                .map(permission -> PermissionDTO.builder()
                        .name(permission.getName())
                        .description(permission.getDescription())
                        .build())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
