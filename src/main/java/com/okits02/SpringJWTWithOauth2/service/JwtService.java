package com.okits02.SpringJWTWithOauth2.service;

import java.text.ParseException;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.SignedJWT;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.IntrospectResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.IntrospectRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.RefreshTokenRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;

public interface JwtService {

    String generateToken(Users users);

    /** Kiem day du: chu ky + {@code exp} + blacklist {@code jti}. Dung cho moi request thuong. */
    SignedJWT verifyToken(String token) throws JOSEException, ParseException;

    /**
     * Nhu {@link #verifyToken(String)} nhung KHONG kiem {@code exp}.
     *
     * <p>Chi dung o {@code /auth/refresh-token} va {@code /auth/logout} - hai cho ma
     * access token het han la chuyen binh thuong. Dung o bat ky cho nao khac la lo hong.
     */
    SignedJWT parseWithoutExpiryCheck(String token) throws JOSEException, ParseException;

    void invalidate(SignedJWT signedJWT) throws ParseException;

    IntrospectResponse introSpect(IntrospectRequest introspectRequest) throws JOSEException, ParseException;

    String issueRefreshToken(Users user);

    /** Thu hoi mot refresh token (logout). Idempotent: token khong con cung khong loi. */
    void revokeRefreshToken(String refreshToken);

    void revokeAllRefreshTokens(String userId);

    AuthenticationResponse refreshToken(RefreshTokenRequest refreshTokenRequest);

    /** So giay access token con song, de tra ve cho client qua {@code expiresIn}. */
    long accessTokenTtlSeconds();
}
