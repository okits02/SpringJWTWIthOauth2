package com.okits02.SpringJWTWithOauth2.service.impl;

import java.text.ParseException;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nimbusds.jose.JOSEException;
import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.model.dto.ChangePassDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.AuthenticationRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.LogoutRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.service.AuthenticationService;
import com.okits02.SpringJWTWithOauth2.service.JwtService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationServiceImpl implements AuthenticationService {
    UserRepository userRepository;
    PasswordEncoder passwordEncoder;
    JwtService jwtService;

    @Override
    public AuthenticationResponse authentication(AuthenticationRequest authenticationRequest) {
        var user = userRepository
                .findByUserName(authenticationRequest.getUsername())
                .orElseThrow(
                        () -> new AppException(ErrorCode.UNAUTHENTICATED)); // Exception -> taikhoan or email khong dung
        boolean matches = passwordEncoder.matches(authenticationRequest.getPassword(), user.getPassword());
        if (!matches) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        return AuthenticationResponse.builder()
                .token(jwtService.generateToken(user))
                .refreshToken(jwtService.issueRefreshToken(user))
                .expiresIn(jwtService.accessTokenTtlSeconds())
                .authenticated(true)
                .build();
    }

    @Override
    public void logout(LogoutRequest logoutRequest) {
        try {
            var signToken = jwtService.parseWithoutExpiryCheck(logoutRequest.getToken());
            jwtService.invalidate(signToken);
            jwtService.revokeRefreshToken(logoutRequest.getRefreshToken());
        } catch (ParseException | JOSEException e) {
            log.warn("Logout voi token khong doc duoc: {}", e.getMessage());
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
    }

    @Override
    @Transactional
    public void changePassword(ChangePassDTO request) {
        String userName = SecurityContextHolder.getContext().getAuthentication().getName();
        Users user =
                userRepository.findByUserName(userName).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Doi mat khau phai day moi phien ra, ke ca phien hien tai: day thuong la
        // phan ung khi nghi bi chiem tai khoan, giu phien cu song la vo nghia.
        jwtService.revokeAllRefreshTokens(user.getId());
    }
}
