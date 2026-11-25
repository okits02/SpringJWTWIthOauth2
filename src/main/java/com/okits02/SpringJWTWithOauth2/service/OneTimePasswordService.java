package com.okits02.SpringJWTWithOauth2.service;

import com.okits02.SpringJWTWithOauth2.model.entity.OneTimePassword;

public interface OneTimePasswordService {
    String createOneTimePassword(OneTimePassword oneTimePassword);

    Boolean checkValidOTP(String otp);
}
