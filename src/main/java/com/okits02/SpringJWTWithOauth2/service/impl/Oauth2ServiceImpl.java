package com.okits02.SpringJWTWithOauth2.service.impl;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

import com.okits02.SpringJWTWithOauth2.constant.PredefinedRole;
import com.okits02.SpringJWTWithOauth2.enums.AuthProvide;
import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.model.dto.GoogleUserDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.Oauth2GoogleResponse;
import com.okits02.SpringJWTWithOauth2.model.entity.Role;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.repository.Oauth2.GoogleClient;
import com.okits02.SpringJWTWithOauth2.repository.Oauth2.GoogleUserInfo;
import com.okits02.SpringJWTWithOauth2.repository.RoleRepository;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.service.JwtService;
import com.okits02.SpringJWTWithOauth2.service.Oauth2Service;

import feign.FeignException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Oauth2ServiceImpl implements Oauth2Service {
    UserRepository userRepository;
    RoleRepository roleRepository;
    JwtService jwtService;
    GoogleClient googleClient;
    GoogleUserInfo googleUserInfo;

    @NonFinal
    @Value("${spring.security.oauth2.resourceserver.opaquetoken.client-id}")
    private String CLIENT_ID;

    @NonFinal
    @Value("${spring.security.oauth2.resourceserver.opaquetoken.client-secret}")
    private String CLIENT_SECRET;

    @NonFinal
    @Value("${app.oauth2.redirect-uri}")
    private String REDIRECT_URI;

    @NonFinal
    protected final String GRANT_TYPE = "authorization_code";

    @Override
    public AuthenticationResponse oauth2Authentication(String code, String rawProvider) {
        AuthProvide authProvider = parseProvide(rawProvider);

        // Hien chi Google co implementation. Khi them Facebook/Apple, thay
        // cho nay bang router chon OAuth2Provider theo authProvider.
        if (authProvider != AuthProvide.GOOGLE) {
            throw new AppException(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
        }

        Oauth2GoogleResponse tokenResponse;
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("code", code);
            form.add("client_id", CLIENT_ID);
            form.add("client_secret", CLIENT_SECRET);
            form.add("redirect_uri", REDIRECT_URI);
            form.add("grant_type", GRANT_TYPE);
            tokenResponse = googleClient.exchangeToken(form);
        } catch (FeignException e) {
            log.warn("Google token exchange failed: {}", e.contentUTF8());
            throw new AppException(ErrorCode.OAUTH2_TOKEN_EXCHANGE_FAILED);
        }

        if (Objects.isNull(tokenResponse) || !StringUtils.hasText(tokenResponse.getAccessToken())) {
            throw new AppException(ErrorCode.OAUTH2_TOKEN_EXCHANGE_FAILED);
        }

        GoogleUserDTO googleUserResponse;
        try {
            googleUserResponse = googleUserInfo.getUserInfo("json", tokenResponse.getAccessToken());
        } catch (FeignException e) {
            log.warn("Google user info request failed: {}", e.contentUTF8());
            throw new AppException(ErrorCode.OAUTH2_USER_INFO_FAILED);
        }

        if (Objects.isNull(googleUserResponse) || !StringUtils.hasText(googleUserResponse.getEmail())) {
            throw new AppException(ErrorCode.OAUTH2_INVALID_USER_INFO);
        }

        Role defaultRole = roleRepository
                .findByName(PredefinedRole.ROLE_USER)
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        var user = userRepository
                .findByUserName(googleUserResponse.getEmail())
                .orElseGet(() -> provisionUser(googleUserResponse, defaultRole));

        return AuthenticationResponse.builder()
                .token(jwtService.generateToken(user))
                .refreshToken(jwtService.issueRefreshToken(user))
                .expiresIn(jwtService.accessTokenTtlSeconds())
                .authenticated(true)
                .build();
    }

    /** Tao user moi tu thong tin Google. Hibernate ghi kem link user_roles. */
    private Users provisionUser(GoogleUserDTO googleUserResponse, Role defaultRole) {
        return userRepository.save(Users.builder()
                .userName(googleUserResponse.getEmail())
                .email(googleUserResponse.getEmail())
                .firstName(googleUserResponse.getGivenName())
                .lastName(googleUserResponse.getFamilyName())
                .authProvider(AuthProvide.GOOGLE)
                .roles(new HashSet<>(Set.of(defaultRole)))
                .build());
    }

    /**
     * Doi path variable thanh enum. Tu viet thay vi de Spring tu bind vi:
     * - Spring bind enum phan biet chu hoa/thuong, nen "/google" se tra 400.
     * - LOCAL co trong enum nhung khong phai provider OAuth2, phai chan lai.
     */
    private AuthProvide parseProvide(String raw) {
        try {
            AuthProvide provide = AuthProvide.valueOf(raw.toUpperCase());
            if (provide == AuthProvide.LOCAL) {
                throw new AppException(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
            }
            return provide;
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
        }
    }
}
