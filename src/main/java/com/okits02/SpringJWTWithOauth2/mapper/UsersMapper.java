package com.okits02.SpringJWTWithOauth2.mapper;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.UserInfoDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.UserResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserUpdateRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;

@Component
public class UsersMapper {

    // ================= request -> entity =================

    /** UserRequest -> Users moi. Password do service set sau khi encode. */
    public Users toEntity(UserRequest userRequest) {
        if (userRequest == null) return null;

        return Users.builder()
                .userName(toLowerCase(userRequest.getUsername()))
                .email(normalizeEmail(userRequest.getEmail()))
                .phone(trim(userRequest.getPhone()))
                .firstName(trim(userRequest.getFirstName()))
                .lastName(trim(userRequest.getLastName()))
                .dob(userRequest.getDob())
                .build();
    }

    public void updateEntity(Users users, UserUpdateRequest request) {
        if (users == null || request == null) return;

        if (request.getUsername() != null) users.setUserName(toLowerCase(request.getUsername()));
        if (request.getEmail() != null) users.setEmail(normalizeEmail(request.getEmail()));
        if (request.getPhone() != null) users.setPhone(trim(request.getPhone()));
        if (request.getFirstName() != null) users.setFirstName(trim(request.getFirstName()));
        if (request.getLastName() != null) users.setLastName(trim(request.getLastName()));
        if (request.getDob() != null) users.setDob(request.getDob());
    }

    public void updateMyInfo(Users users, UserInfoDTO request) {
        if (users == null || request == null) return;

        if (request.getUserName() != null) users.setUserName(toLowerCase(request.getUserName()));
        if (request.getPhone() != null) users.setPhone(trim(request.getPhone()));
        if (request.getFirstName() != null) users.setFirstName(trim(request.getFirstName()));
        if (request.getLastName() != null) users.setLastName(trim(request.getLastName()));
        if (request.getDob() != null) users.setDob(request.getDob());
    }

    public UserResponse toResponse(Users users) {
        if (users == null) return null;

        return UserResponse.builder()
                .id(users.getId())
                .userName(users.getUserName())
                .email(users.getEmail())
                .phone(users.getPhone())
                .firstName(users.getFirstName())
                .lastName(users.getLastName())
                .dob(users.getDob())
                .roles(toRoleDTOs(users))
                .build();
    }

    public UserInfoDTO toUserInfoDTO(Users users) {
        if (users == null) return null;

        UserInfoDTO dto = new UserInfoDTO();
        dto.setUserName(users.getUserName());
        dto.setPhone(users.getPhone());
        dto.setFirstName(users.getFirstName());
        dto.setLastName(users.getLastName());
        dto.setDob(users.getDob());
        return dto;
    }

    private Set<RoleDTO> toRoleDTOs(Users users) {
        if (users.getRoles() == null || users.getRoles().isEmpty()) {
            return new LinkedHashSet<>();
        }
        return users.getRoles().stream()
                .map(role -> RoleDTO.builder()
                        .name(role.getName())
                        .description(role.getDescription())
                        .build())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String normalizeEmail(String value) {
        return toLowerCase(value);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String toLowerCase(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
