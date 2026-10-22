package com.okits02.SpringJWTWithOauth2.service;

public interface EmailService {
    void sendEmail(String email, String userName, String userId);
}
