package com.okits02.SpringJWTWithOauth2.model.redis;

import lombok.Builder;

@Builder
public record RefreshToken(String refreshToken, String userId) {}
