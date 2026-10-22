package com.okits02.SpringJWTWithOauth2.entity;

import java.io.Serializable;
import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import org.springframework.data.redis.core.index.Indexed;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash("refresh_token")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RefreshToken implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    String id;

    @Indexed
    String token;

    @Indexed
    String userId;

    String userEmail;

    Instant expiryTime;

    /** TTL tính bằng giây - Redis tự xoá key khi hết. */
    @TimeToLive
    Long timeToLive;
}
