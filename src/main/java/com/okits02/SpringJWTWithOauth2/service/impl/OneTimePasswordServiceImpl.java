package com.okits02.SpringJWTWithOauth2.service.impl;

import org.springframework.stereotype.Service;

import com.okits02.SpringJWTWithOauth2.model.entity.OneTimePassword;
import com.okits02.SpringJWTWithOauth2.service.OneTimePasswordService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OneTimePasswordServiceImpl implements OneTimePasswordService {
    @Override
    public String createOneTimePassword(OneTimePassword oneTimePassword) {
        return "";
    }

    @Override
    public Boolean checkValidOTP(String otp) {
        return null;
    }
}
