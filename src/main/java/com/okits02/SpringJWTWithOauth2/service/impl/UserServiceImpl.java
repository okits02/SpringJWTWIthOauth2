package com.okits02.SpringJWTWithOauth2.service.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.okits02.SpringJWTWithOauth2.constant.PredefinedRole;
import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.mapper.UsersMapper;
import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.UserInfoDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.UserResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.UsersListResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserUpdateRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.Role;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.projection.UserSummaryProjection;
import com.okits02.SpringJWTWithOauth2.repository.RoleRepository;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.service.UserService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserServiceImpl implements UserService {
    UserRepository userRepository;
    RoleRepository roleRepository;
    UsersMapper usersMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse save(UserRequest request) throws AppException {
        userNameExits(request.getUsername());
        emailExits(request.getEmail());
        Users newUser = usersMapper.toEntity(request);
        newUser.setPassword(passwordEncoder.encode(request.getPassword()));
        HashSet<Role> roles = new HashSet<>();
        roleRepository.findById(PredefinedRole.ROLE_USER).ifPresent(roles::add);
        newUser.setRoles(roles);
        // Vi pham unique key khong bat o day - GlobalExceptionHandler phan loai theo
        // ten constraint nen phan biet duoc trung user_name / email / phone.
        // Luu y khi them @Transactional vao method nay: flush se bi hoan tới luc
        // commit, tuc SAU khi method return, nen try/catch quanh save() se khong
        // bat duoc gi nua (Users.id la GenerationType.UUID -> INSERT khong chay ngay).
        newUser = userRepository.save(newUser);
        return usersMapper.toResponse(newUser);
    }

    @Override
    @Transactional
    public UserResponse updateUser(String userId, UserUpdateRequest request) throws AppException {
        Users users =
                userRepository.findByUserName(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        usersMapper.updateEntity(users, request);
        if (request.getRoles() != null) {
            var roles = roleRepository.findAllById(
                    request.getRoles().stream().map(RoleDTO::getName).toList());
            users.setRoles(new HashSet<>(roles));
        }
        users = userRepository.save(users);
        return usersMapper.toResponse(users);
    }

    @Override
    @Transactional
    public UserResponse updateMyInfo(UserInfoDTO request) {
        var context = SecurityContextHolder.getContext();
        String name = context.getAuthentication().getName();
        Users users = userRepository.findByUserName(name).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        usersMapper.updateMyInfo(users, request);
        return usersMapper.toResponse(userRepository.save(users));
    }

    @Override
    @Transactional(readOnly = true)
    public UserInfoDTO getMyInfo() {
        var context = SecurityContextHolder.getContext();
        String name = context.getAuthentication().getName();
        Users users = userRepository.findByUserName(name).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return usersMapper.toUserInfoDTO(users);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(String userId) {
        Users users = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return usersMapper.toResponse(users);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Users> users = userRepository.findAll(pageable);
        return users.map(usersMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UsersListResponse> searchFullTextUsers(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return userRepository.searchFullTextUsers(keyword, pageable).map(UserServiceImpl::toListResponse);
    }

    private void userNameExits(String name) {
        if (name == null || name.isEmpty()) {
            throw new AppException(ErrorCode.USER_NAME_NOT_BLANK);
        }
        if (userRepository.existsByUserName(name)) {
            throw new AppException(ErrorCode.USER_NAME_EXISTS);
        }
    }

    private void emailExits(String email) {
        if (email == null || email.isEmpty()) {
            throw new AppException(ErrorCode.EMAIL_NOT_BLANK);
        }
        if (userRepository.existsByEmail(email)) {
            throw new AppException(ErrorCode.EMAIL_EXISTS);
        }
    }

    private static UsersListResponse toListResponse(UserSummaryProjection p) {
        String roles = p.getRoles();
        return UsersListResponse.builder()
                .id(p.getId())
                .userName(p.getUserName())
                .email(p.getEmail())
                .phone(p.getPhone())
                .firstName(p.getFirstName())
                .lastName(p.getLastName())
                .dob(p.getDob())
                .roles(
                        roles == null || roles.isBlank()
                                ? new LinkedHashSet<>()
                                : new LinkedHashSet<>(Arrays.asList(roles.split(","))))
                .build();
    }
}
