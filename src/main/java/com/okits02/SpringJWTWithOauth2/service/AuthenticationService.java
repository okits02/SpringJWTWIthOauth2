package com.okits02.SpringJWTWithOauth2.service;

import com.okits02.SpringJWTWithOauth2.model.dto.ChangePassDTO;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.AuthenticationRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.LogoutRequest;

/**
 * Xac thuc bang tai khoan noi bo (authProvider = LOCAL): dang nhap, dang
 * xuat, doi mat khau, lay lai mat khau.
 *
 * <p>Viec cap va vo hieu hoa token thuoc {@link JwtService}; service nay
 * chi chiu trach nhiem xac minh danh tinh roi uy quyen xuong.
 */
public interface AuthenticationService {

    AuthenticationResponse authentication(AuthenticationRequest authenticationRequest);

    void logout(LogoutRequest logoutRequest);

    void changePassword(ChangePassDTO request);
}
