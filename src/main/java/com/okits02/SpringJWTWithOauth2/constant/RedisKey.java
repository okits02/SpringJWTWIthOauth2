package com.okits02.SpringJWTWithOauth2.constant;

public final class RedisKey {

    private static final String PREFIX = "auth:";

    private RedisKey() {}

    public static String refresh(String tokenHash) {
        return PREFIX + "refresh:" + tokenHash;
    }

    public static String refreshUsed(String tokenHash) {
        return PREFIX + "refresh:used:" + tokenHash;
    }

    public static String refreshByUser(String userId) {
        return PREFIX + "refresh:user:" + userId;
    }
}
