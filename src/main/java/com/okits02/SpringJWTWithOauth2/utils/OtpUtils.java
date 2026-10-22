package com.okits02.SpringJWTWithOauth2.utils;

import java.util.Random;

public class OtpUtils {
    public static String generateOtp() {
        int otpLength = 6;
        Random random = new Random();
        StringBuffer otp = new StringBuffer();
        for (int i = 0; i < otpLength; i++) {
            otp.append(random.nextInt(10));
        }
        return otp.toString();
    }
}
