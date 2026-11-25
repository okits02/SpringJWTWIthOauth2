package com.okits02.SpringJWTWithOauth2.service.impl;

import java.text.ParseException;
import java.time.Duration;
import java.util.Date;
import java.util.StringJoiner;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.KeyLengthException;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.IntrospectResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.IntrospectRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.RefreshTokenRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.InvalidatedToken;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.repository.InvalidatedTokenRepository;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.repository.redis.RefreshTokenStore;
import com.okits02.SpringJWTWithOauth2.repository.redis.RefreshTokenStore.ClaimResult;
import com.okits02.SpringJWTWithOauth2.repository.redis.RefreshTokenStore.ClaimStatus;
import com.okits02.SpringJWTWithOauth2.service.JwtService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JwtServiceImpl implements JwtService {
    UserRepository userRepository;
    InvalidatedTokenRepository invalidatedTokenRepository;
    RefreshTokenStore refreshTokenStore;

    @NonFinal
    @Value("${app.jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${app.jwt.access-token-expiration}")
    private long JWT_ACCESS_TOKEN_EXPIRATION;

    @NonFinal
    @Value("${app.jwt.refresh-token-expiration}")
    private long JWT_REFRESH_TOKEN_EXPIRATION;

    @Override
    public String generateToken(Users users) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder();
        builder.subject(users.getUserName());
        builder.issuer("okits");
        builder.issueTime(new Date());
        builder.jwtID(UUID.randomUUID().toString());
        builder.expirationTime(new Date(new Date().getTime() + JWT_ACCESS_TOKEN_EXPIRATION));
        builder.claim("scope", buildScope(users));
        JWTClaimsSet jwtClaimsSet = builder.build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(header, payload);
        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (KeyLengthException e) {
            throw new RuntimeException(e);
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public SignedJWT verifyToken(String token) throws JOSEException, ParseException {
        return parse(token, true);
    }

    @Override
    public SignedJWT parseWithoutExpiryCheck(String token) throws JOSEException, ParseException {
        return parse(token, false);
    }

    private SignedJWT parse(String token, boolean checkExpiry) throws JOSEException, ParseException {
        JWSVerifier verifier = new MACVerifier(SIGNER_KEY.getBytes());

        SignedJWT signedJWT = SignedJWT.parse(token);

        if (!signedJWT.verify(verifier)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        if (checkExpiry) {
            Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
            if (expiryTime == null || !expiryTime.after(new Date())) {
                throw new AppException(ErrorCode.UNAUTHENTICATED);
            }
        }

        String jti = signedJWT.getJWTClaimsSet().getJWTID();
        if (jti == null || invalidatedTokenRepository.existsById(jti)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        return signedJWT;
    }

    @Override
    public void invalidate(SignedJWT signedJWT) throws ParseException {
        String jit = signedJWT.getJWTClaimsSet().getJWTID();
        Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
        invalidatedTokenRepository.save(
                InvalidatedToken.builder().id(jit).expiresAt(expiryTime).build());
    }

    @Override
    public IntrospectResponse introSpect(IntrospectRequest introspectRequest) throws JOSEException, ParseException {
        var token = introspectRequest.getToken();
        boolean isVerified = true;
        try {
            verifyToken(token);
        } catch (AppException e) {
            isVerified = false;
        }
        return IntrospectResponse.builder().authenticated(isVerified).build();
    }

    @Override
    public String issueRefreshToken(Users user) {
        String refreshToken = UUID.randomUUID().toString();
        refreshTokenStore.save(refreshToken, user.getId(), Duration.ofMillis(JWT_REFRESH_TOKEN_EXPIRATION));
        return refreshToken;
    }

    @Override
    public void revokeRefreshToken(String refreshToken) {
        refreshTokenStore.claim(refreshToken);
    }

    @Override
    public void revokeAllRefreshTokens(String userId) {
        refreshTokenStore.deleteAllByUserId(userId);
    }

    @Override
    public AuthenticationResponse refreshToken(RefreshTokenRequest refreshTokenRequest) {
        ClaimResult claim = refreshTokenStore.claim(refreshTokenRequest.getRefreshToken());

        if (claim.status() == ClaimStatus.REPLAY) {
            log.warn("Refresh token da dung bi dung lai, thu hoi toan bo phien cua user {}", claim.userId());
            refreshTokenStore.deleteAllByUserId(claim.userId());
            throw new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }
        if (claim.status() != ClaimStatus.CLAIMED) {
            throw new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        Users user = userRepository
                .findById(claim.userId())
                .orElseThrow(() -> new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND));

        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            refreshTokenStore.deleteAllByUserId(user.getId());
            throw new AppException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        return AuthenticationResponse.builder()
                .token(generateToken(user))
                .refreshToken(issueRefreshToken(user))
                .expiresIn(accessTokenTtlSeconds())
                .authenticated(true)
                .build();
    }

    @Override
    public long accessTokenTtlSeconds() {
        return JWT_ACCESS_TOKEN_EXPIRATION / 1000;
    }

    private String buildScope(Users users) {
        StringJoiner scope = new StringJoiner(" ");
        if (!CollectionUtils.isEmpty(users.getRoles())) {
            users.getRoles().forEach(role -> {
                scope.add("ROLE_" + role.getName());
                if (!CollectionUtils.isEmpty(role.getPermissions())) {
                    role.getPermissions().forEach(permission -> scope.add(permission.getName()));
                }
            });
        }
        return scope.toString();
    }
}
