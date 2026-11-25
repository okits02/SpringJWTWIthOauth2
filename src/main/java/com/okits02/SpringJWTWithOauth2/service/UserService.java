package com.okits02.SpringJWTWithOauth2.service;

import org.springframework.data.domain.Page;

import com.okits02.SpringJWTWithOauth2.model.dto.UserInfoDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.UserResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.UsersListResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserUpdateRequest;

public interface UserService {
    public UserResponse save(UserRequest request);

    public UserResponse updateUser(String userId, UserUpdateRequest request);

    public UserResponse updateMyInfo(UserInfoDTO request);

    public UserInfoDTO getMyInfo();

    public UserResponse getById(String userId);

    public Page<UserResponse> getAll(int page, int size);

    public Page<UsersListResponse> searchFullTextUsers(String keyword, int page, int size);
}
