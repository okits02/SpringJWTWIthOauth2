package com.okits02.SpringJWTWithOauth2.repository.redis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import com.okits02.SpringJWTWithOauth2.constant.RedisKey;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RefreshTokenStore {

    static String HASH_ALGORITHM = "SHA-256";

    static RedisScript<String> CLAIM_SCRIPT = claimScript();

    StringRedisTemplate redis;

    /** So refresh token (= so thiet bi) toi da cho mot user. Quyet dinh D3. */
    @NonFinal
    @Value("${app.jwt.max-sessions-per-user:5}")
    int maxTokensPerUser;

    public void save(String refreshToken, String userId, Duration ttl) {
        String tokenHash = hash(refreshToken);
        String indexKey = RedisKey.refreshByUser(userId);
        // Score tinh bang MILLISECOND, khong phai giay: hai lan dang nhap trong cung
        // mot giay se co score bang nhau, luc do ZSET xep theo thu tu chu cai cua
        // member (hash) nen "token cu nhat" trong evictOldest se la mot token bat ky.
        long nowMillis = Instant.now().toEpochMilli();
        double expiresAtMillis = (double) nowMillis + ttl.toMillis();

        redis.opsForValue().set(RedisKey.refresh(tokenHash), userId, ttl);
        redis.opsForZSet().removeRangeByScore(indexKey, Double.NEGATIVE_INFINITY, nowMillis);
        redis.opsForZSet().add(indexKey, tokenHash, expiresAtMillis);
        evictOldest(indexKey);
        redis.expire(indexKey, ttl);
    }

    public ClaimResult claim(String refreshToken) {
        String tokenHash = hash(refreshToken);
        String raw = redis.execute(CLAIM_SCRIPT, List.of(RedisKey.refresh(tokenHash), RedisKey.refreshUsed(tokenHash)));

        if (raw == null || raw.equals("NONE")) {
            return new ClaimResult(ClaimStatus.NONE, null);
        }
        if (raw.startsWith("CLAIMED:")) {
            return new ClaimResult(ClaimStatus.CLAIMED, raw.substring("CLAIMED:".length()));
        }
        if (raw.startsWith("REPLAY:")) {
            return new ClaimResult(ClaimStatus.REPLAY, raw.substring("REPLAY:".length()));
        }
        return new ClaimResult(ClaimStatus.NONE, null);
    }

    public void deleteAllByUserId(String userId) {
        String indexKey = RedisKey.refreshByUser(userId);
        Set<String> hashes = redis.opsForZSet().range(indexKey, 0, -1);

        if (hashes != null && !hashes.isEmpty()) {
            redis.delete(keysOf(hashes));
        }
        redis.delete(indexKey);
    }

    private void evictOldest(String indexKey) {
        Set<String> excess = redis.opsForZSet().range(indexKey, 0, -(maxTokensPerUser + 1L));

        if (excess != null && !excess.isEmpty()) {
            redis.delete(keysOf(excess));
            redis.opsForZSet().remove(indexKey, excess.toArray());
        }
    }

    private static List<String> keysOf(Set<String> tokenHashes) {
        List<String> keys = new ArrayList<>(tokenHashes.size() * 2);
        for (String tokenHash : tokenHashes) {
            keys.add(RedisKey.refresh(tokenHash));
            keys.add(RedisKey.refreshUsed(tokenHash));
        }
        return keys;
    }

    private static RedisScript<String> claimScript() {
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setResultType(String.class);
        script.setScriptText(
                """
				local owner = redis.call('GET', KEYS[1])
				if owner then
				local pttl = redis.call('PTTL', KEYS[1])
				redis.call('DEL', KEYS[1])
				if pttl and pttl > 0 then
					redis.call('SET', KEYS[2], owner, 'PX', pttl)
				end
				return 'CLAIMED:' .. owner
				end
				local used = redis.call('GET', KEYS[2])
				if used then
				return 'REPLAY:' .. used
				end
				return 'NONE'
				""");
        return script;
    }

    private static String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance(HASH_ALGORITHM);
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK thieu " + HASH_ALGORITHM, e);
        }
    }

    public enum ClaimStatus {
        CLAIMED,
        REPLAY,
        NONE
    }

    public record ClaimResult(ClaimStatus status, String userId) {}
}
