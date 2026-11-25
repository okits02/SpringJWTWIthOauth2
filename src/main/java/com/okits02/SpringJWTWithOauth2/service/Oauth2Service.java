package com.okits02.SpringJWTWithOauth2.service;

import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;

/**
 * Dang nhap qua provider ben thu ba (Google, sau nay Facebook/Apple).
 *
 * <p>Tach rieng khoi {@link AuthenticationService} vi luong hoan toan khac:
 * khong co mat khau, phai goi ra ngoai qua HTTP, va moi provider tra ve
 * thong tin theo mot dinh dang rieng.
 */
public interface Oauth2Service {

    /**
     * @param code authorization code provider tra ve qua browser
     * @param rawProvider ten provider lay tu path variable, chua chuan hoa
     */
    AuthenticationResponse oauth2Authentication(String code, String rawProvider);
}
