package com.okits02.SpringJWTWithOauth2.service.impl;

import org.springframework.stereotype.Service;

import com.okits02.SpringJWTWithOauth2.repository.EmailOutboxRepository;
import com.okits02.SpringJWTWithOauth2.service.EmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {
    private final EmailOutboxRepository emailOutboxRepository;

    @Override
    public void sendEmail(String email, String userName, String userId) {}
}
