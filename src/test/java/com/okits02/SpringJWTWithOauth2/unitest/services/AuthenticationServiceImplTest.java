package com.okits02.SpringJWTWithOauth2.unitest.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.text.ParseException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.SignedJWT;
import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.model.dto.ChangePassDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.AuthenticationRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.LogoutRequest;
import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.service.JwtService;
import com.okits02.SpringJWTWithOauth2.service.impl.AuthenticationServiceImpl;

/**
 * Chi kiem tra xac thuc bang tai khoan noi bo. Viec cap/kiem tra token
 * duoc mock qua {@link JwtService} va test rieng o {@code JwtServiceImplTest}.
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    @InjectMocks
    private AuthenticationServiceImpl authenticationService;

    @Test
    void authentication_whenUserNotFound_throwsUnauthenticated() {
        AuthenticationRequest request = new AuthenticationRequest("missing", "Strong1!");
        when(userRepository.findByUserName("missing")).thenReturn(Optional.empty());

        // Khong phan biet "sai tai khoan" voi "sai mat khau" - tranh lo
        // thong tin tai khoan nao ton tai.
        assertThatThrownBy(() -> authenticationService.authentication(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHENTICATED);
    }

    @Test
    void authentication_whenWrongPassword_throwsUnauthenticated() {
        Users user = Users.builder()
                .id("u1")
                .userName("alice01")
                .password(passwordEncoder.encode("Correct1!"))
                .build();
        when(userRepository.findByUserName("alice01")).thenReturn(Optional.of(user));

        AuthenticationRequest request = new AuthenticationRequest("alice01", "Wrong1!");

        assertThatThrownBy(() -> authenticationService.authentication(request))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHENTICATED);

        verify(jwtService, never()).generateToken(any(Users.class));
    }

    @Test
    void authentication_whenValid_returnsTokenAndRefreshToken() {
        Users user = Users.builder()
                .id("u1")
                .userName("alice01")
                .password(passwordEncoder.encode("Strong1!"))
                .build();
        when(userRepository.findByUserName("alice01")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("access-token-1");
        when(jwtService.issueRefreshToken(user)).thenReturn("refresh-1");

        AuthenticationRequest request = new AuthenticationRequest("alice01", "Strong1!");
        AuthenticationResponse response = authenticationService.authentication(request);

        assertThat(response.getAuthenticated()).isTrue();
        assertThat(response.getToken()).isEqualTo("access-token-1");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-1");
    }

    @Test
    void logout_invalidatesAccessTokenAndDeletesRefreshToken() throws JOSEException, ParseException {
        SignedJWT signedJWT = org.mockito.Mockito.mock(SignedJWT.class);
        when(jwtService.parseWithoutExpiryCheck("access-token-1")).thenReturn(signedJWT);

        LogoutRequest request = new LogoutRequest();
        request.setToken("access-token-1");
        request.setRefreshToken("refresh-1");

        authenticationService.logout(request);

        verify(jwtService).invalidate(signedJWT);
        verify(jwtService).revokeRefreshToken("refresh-1");
        verify(jwtService, never()).verifyToken(anyString());
    }

    @Test
    void logout_whenTokenMalformed_throwsUnauthenticatedNotRuntimeException() throws JOSEException, ParseException {
        when(jwtService.parseWithoutExpiryCheck("khong-phai-jwt")).thenThrow(new ParseException("bad", 0));

        LogoutRequest request = new LogoutRequest();
        request.setToken("khong-phai-jwt");
        request.setRefreshToken("refresh-1");

        assertThatThrownBy(() -> authenticationService.logout(request))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHENTICATED);

        verify(jwtService, never()).revokeRefreshToken(anyString());
    }

    @Nested
    class ChangePassword {

        @BeforeEach
        void setAuthenticatedUser() {
            SecurityContextHolder.getContext()
                    .setAuthentication(new UsernamePasswordAuthenticationToken("alice01", null, List.of()));
        }

        @AfterEach
        void clearContext() {
            SecurityContextHolder.clearContext();
        }

        @Test
        void changePassword_whenOldPasswordCorrect_savesNewHashAndRevokesEverySession() {
            Users user = Users.builder()
                    .id("u1")
                    .userName("alice01")
                    .password(passwordEncoder.encode("Old@1234"))
                    .build();
            when(userRepository.findByUserName("alice01")).thenReturn(Optional.of(user));

            authenticationService.changePassword(new ChangePassDTO("Old@1234", "New@5678"));

            ArgumentCaptor<Users> captor = ArgumentCaptor.forClass(Users.class);
            verify(userRepository).save(captor.capture());
            String hashMoi = captor.getValue().getPassword();

            // Phai luu HASH, khong phai mat khau tho.
            assertThat(hashMoi).isNotEqualTo("New@5678");
            assertThat(passwordEncoder.matches("New@5678", hashMoi)).isTrue();
            assertThat(passwordEncoder.matches("Old@1234", hashMoi)).isFalse();

            // Doi mat khau phai day moi phien ra.
            verify(jwtService).revokeAllRefreshTokens("u1");
        }

        @Test
        void changePassword_whenOldPasswordWrong_throwsAndChangesNothing() {
            Users user = Users.builder()
                    .id("u1")
                    .userName("alice01")
                    .password(passwordEncoder.encode("Old@1234"))
                    .build();
            when(userRepository.findByUserName("alice01")).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> authenticationService.changePassword(new ChangePassDTO("Sai@1234", "New@5678")))
                    .isInstanceOf(AppException.class)
                    .extracting(e -> ((AppException) e).getErrorCode())
                    .isEqualTo(ErrorCode.UNAUTHENTICATED);

            verify(userRepository, never()).save(any(Users.class));
            verify(jwtService, never()).revokeAllRefreshTokens(anyString());
        }
    }
}
