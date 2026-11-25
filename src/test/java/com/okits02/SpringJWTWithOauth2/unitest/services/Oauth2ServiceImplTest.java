package com.okits02.SpringJWTWithOauth2.unitest.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.okits02.SpringJWTWithOauth2.exception.AppException;
import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.repository.Oauth2.GoogleClient;
import com.okits02.SpringJWTWithOauth2.repository.Oauth2.GoogleUserInfo;
import com.okits02.SpringJWTWithOauth2.repository.RoleRepository;
import com.okits02.SpringJWTWithOauth2.repository.UserRepository;
import com.okits02.SpringJWTWithOauth2.service.JwtService;
import com.okits02.SpringJWTWithOauth2.service.impl.Oauth2ServiceImpl;

/**
 * Cac test cho luong doi code -> token -> userinfo da bi comment tu truoc
 * khi chuyen GoogleClient sang MultiValueMap; chung nam trong
 * AuthenticationServiceImplTest cu va can viet lai theo signature moi
 * {@code oauth2Authentication(code, provider)}.
 *
 * <p>Hien tai chi cover phan dinh tuyen provider - phan khong can goi ra
 * ngoai nen chay duoc ngay.
 */
@ExtendWith(MockitoExtension.class)
class Oauth2ServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private GoogleClient googleClient;

    @Mock
    private GoogleUserInfo googleUserInfo;

    @InjectMocks
    private Oauth2ServiceImpl oauth2Service;

    @Test
    void oauth2Authentication_whenProviderUnknown_throwsProviderNotSupported() {
        assertThatThrownBy(() -> oauth2Service.oauth2Authentication("any-code", "tiktok"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
    }

    @Test
    void oauth2Authentication_whenProviderIsLocal_throwsProviderNotSupported() {
        assertThatThrownBy(() -> oauth2Service.oauth2Authentication("any-code", "local"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
    }

    @Test
    void oauth2Authentication_whenProviderNotImplemented_throwsProviderNotSupported() {
        // FACEBOOK co trong enum nhung chua co implementation.
        assertThatThrownBy(() -> oauth2Service.oauth2Authentication("any-code", "facebook"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.OAUTH2_PROVIDER_NOT_SUPPORTED);
    }
}
