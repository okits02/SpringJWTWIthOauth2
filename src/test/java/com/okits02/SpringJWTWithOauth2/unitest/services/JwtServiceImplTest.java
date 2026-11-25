package com.okits02.SpringJWTWithOauth2.unitest.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.text.ParseException;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.JOSEException;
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
import com.okits02.SpringJWTWithOauth2.service.impl.JwtServiceImpl;

@ExtendWith(MockitoExtension.class)
class JwtServiceImplTest {

    private static final String SIGNER_KEY = "8XhJGP0154kAnQuNfNTLozGf9ZegnFfISt88v4uq3uSIX6N4gyj5AtRhy8XxLK0Q";

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenStore refreshTokenStore;

    @Mock
    private InvalidatedTokenRepository invalidatedTokenRepository;

    @InjectMocks
    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtService, "SIGNER_KEY", SIGNER_KEY);
        ReflectionTestUtils.setField(jwtService, "JWT_ACCESS_TOKEN_EXPIRATION", 3600000L);
        ReflectionTestUtils.setField(jwtService, "JWT_REFRESH_TOKEN_EXPIRATION", 60000L);
    }

    @Test
    void generateToken_putsUserNameInSubject() throws ParseException {
        Users user = Users.builder().id("u1").userName("alice01").build();

        String token = jwtService.generateToken(user);

        SignedJWT signedJWT = SignedJWT.parse(token);
        assertThat(signedJWT.getJWTClaimsSet().getSubject()).isEqualTo("alice01");
        assertThat(signedJWT.getJWTClaimsSet().getJWTID()).isNotBlank();
        assertThat(signedJWT.getJWTClaimsSet().getExpirationTime()).isAfter(new Date());
    }

    @Test
    void verifyToken_whenInvalidated_throwsUnauthenticated() {
        Users user = Users.builder().id("u1").userName("alice01").build();
        String token = jwtService.generateToken(user);
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(true);

        assertThatThrownBy(() -> jwtService.verifyToken(token))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHENTICATED);
    }

    @Test
    void introspect_whenTokenValid_returnsAuthenticatedTrue() throws JOSEException, ParseException {
        Users user = Users.builder().id("u1").userName("alice01").build();
        String token = jwtService.generateToken(user);
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(false);

        IntrospectResponse response =
                jwtService.introSpect(IntrospectRequest.builder().token(token).build());

        assertThat(response.getAuthenticated()).isTrue();
    }

    @Test
    void introspect_whenTokenInvalidated_returnsAuthenticatedFalse() throws JOSEException, ParseException {
        Users user = Users.builder().id("u1").userName("alice01").build();
        String token = jwtService.generateToken(user);
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(true);

        IntrospectResponse response =
                jwtService.introSpect(IntrospectRequest.builder().token(token).build());

        assertThat(response.getAuthenticated()).isFalse();
    }

    @Test
    void refreshToken_whenOwnerUserNoLongerExists_throwsRefreshTokenNotFound() {
        // Token hop le nhung user da bi xoa: khong duoc cap token moi, va khong
        // duoc phan biet voi "token khong ton tai".
        when(refreshTokenStore.claim("refresh-1")).thenReturn(claimed("u-da-xoa"));
        when(userRepository.findById("u-da-xoa")).thenReturn(Optional.empty());

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");

        assertThatThrownBy(() -> jwtService.refreshToken(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
    }

    @Test
    void refreshToken_whenRefreshTokenMissing_throwsRefreshTokenNotFound() {
        // Token chua tung ton tai, hoac da het TTL.
        when(refreshTokenStore.claim("refresh-1")).thenReturn(new ClaimResult(ClaimStatus.NONE, null));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");

        assertThatThrownBy(() -> jwtService.refreshToken(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
    }

    @Test
    void refreshToken_whenValidRequest_rotatesRefreshTokenWithoutNeedingAccessToken()
            throws JOSEException, ParseException {
        Users user = Users.builder().id("u1").userName("alice01").build();

        when(refreshTokenStore.claim("refresh-1")).thenReturn(claimed("u1"));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));

        // Request chi mang refresh token, khong co access token (cach B).
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");

        AuthenticationResponse response = jwtService.refreshToken(request);

        assertThat(response.getAuthenticated()).isTrue();
        assertThat(response.getToken()).isNotBlank();

        ArgumentCaptor<String> tokenMoi = ArgumentCaptor.forClass(String.class);
        verify(refreshTokenStore).claim("refresh-1");
        verify(refreshTokenStore).save(tokenMoi.capture(), eq("u1"), any(Duration.class));

        // Token tra ve phai dung la token vua ghi vao Redis, va phai KHAC token cu.
        assertThat(response.getRefreshToken())
                .isEqualTo(tokenMoi.getValue())
                .isNotBlank()
                .isNotEqualTo("refresh-1");

        // Luong refresh khong con ghi blacklist: khong co access token de thu hoi.
        verify(invalidatedTokenRepository, never()).save(any(InvalidatedToken.class));
    }

    @Test
    void refreshToken_whenTokenReused_revokesEverySessionOfThatUser() {
        // F11 / OAuth 2.1: dung lai mot token da dung khong chi bi tu choi - toan bo
        // phien cua user bi thu hoi, vi khong phan biet duoc nan nhan voi ke trom.
        when(refreshTokenStore.claim("refresh-1")).thenReturn(new ClaimResult(ClaimStatus.REPLAY, "u1"));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");

        assertThatThrownBy(() -> jwtService.refreshToken(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.REFRESH_TOKEN_NOT_FOUND);

        verify(refreshTokenStore).deleteAllByUserId("u1");
        verify(refreshTokenStore, never()).save(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void refreshToken_whenUserSoftDeleted_throwsAndRevokesSessions() {
        Users deleted =
                Users.builder().id("u1").userName("alice01").isDeleted(true).build();

        when(refreshTokenStore.claim("refresh-1")).thenReturn(claimed("u1"));
        when(userRepository.findById("u1")).thenReturn(Optional.of(deleted));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");

        assertThatThrownBy(() -> jwtService.refreshToken(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.REFRESH_TOKEN_NOT_FOUND);

        verify(refreshTokenStore).deleteAllByUserId("u1");
        verify(refreshTokenStore, never()).save(anyString(), anyString(), any(Duration.class));
    }

    private static ClaimResult claimed(String userId) {
        return new ClaimResult(ClaimStatus.CLAIMED, userId);
    }

    // --- refresh token (truoc day o RefreshTokenServiceImplTest) ---

    @Test
    void revokeRefreshToken_whenTokenNotFound_isIdempotent() {
        when(refreshTokenStore.claim("missing-token")).thenReturn(new ClaimResult(ClaimStatus.NONE, null));

        // Logout hai lan, hoac token da het TTL, khong duoc coi la loi.
        jwtService.revokeRefreshToken("missing-token");

        verify(refreshTokenStore).claim("missing-token");
    }

    @Test
    void revokeRefreshToken_whenTokenExists_claimsToken() {
        when(refreshTokenStore.claim("refresh-1")).thenReturn(claimed("u1"));

        jwtService.revokeRefreshToken("refresh-1");

        verify(refreshTokenStore).claim("refresh-1");
    }

    @Test
    void revokeAllRefreshTokens_deletesEveryTokenOfUser() {
        jwtService.revokeAllRefreshTokens("u1");

        verify(refreshTokenStore).deleteAllByUserId("u1");
    }

    @Test
    void issueRefreshToken_generatesTokenAndTtlFromConfiguredExpiration() {
        Users user = Users.builder().id("u1").email("user1@gmail.com").build();

        String issued = jwtService.issueRefreshToken(user);

        // Nhieu thiet bi (quyet dinh D3): cap token moi KHONG duoc dap token cua
        // thiet bi khac. Tran so thiet bi do RefreshTokenStore.save tu lo.
        verify(refreshTokenStore, never()).deleteAllByUserId(anyString());

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(refreshTokenStore).save(tokenCaptor.capture(), eq("u1"), ttlCaptor.capture());

        assertThat(issued).isEqualTo(tokenCaptor.getValue()).isNotBlank();
        // TTL phai dung don vi millisecond cua config, khong chia 1000, khong doi sang ngay.
        assertThat(ttlCaptor.getValue()).isEqualTo(Duration.ofMillis(60000L));
    }
}
