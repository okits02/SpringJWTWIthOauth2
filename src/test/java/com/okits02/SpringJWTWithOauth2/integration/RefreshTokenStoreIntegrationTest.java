package com.okits02.SpringJWTWithOauth2.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.okits02.SpringJWTWithOauth2.constant.RedisKey;
import com.okits02.SpringJWTWithOauth2.repository.redis.RefreshTokenStore;
import com.okits02.SpringJWTWithOauth2.repository.redis.RefreshTokenStore.ClaimStatus;

/**
 * Chay voi Redis that. Cac test unit deu mock {@link RefreshTokenStore}, nen
 * day la cho duy nhat chung minh duoc: key co dung hash khong, GETDEL co nguyen
 * tu khong, va tran so thiet bi co chay khong.
 */
class RefreshTokenStoreIntegrationTest extends BaseIntegrationTest {

    private static final Duration TTL = Duration.ofMinutes(10);

    @Autowired
    private RefreshTokenStore store;

    @Autowired
    private StringRedisTemplate redis;

    @BeforeEach
    void clearRedis() {
        Set<String> keys = redis.keys("auth:*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
    }

    @Test
    void save_khongBaoGioLuuTokenThatVaoRedis() {
        store.save("token-that-123", "u1", TTL);

        // Key phai la hash. Neu lo ra token that thi mot ban dump Redis la du de
        // ke tan cong doi token moi.
        assertThat(redis.hasKey(RedisKey.refresh("token-that-123"))).isFalse();

        Set<String> indexMembers = redis.opsForZSet().range(RedisKey.refreshByUser("u1"), 0, -1);
        assertThat(indexMembers).isNotNull().doesNotContain("token-that-123").hasSize(1);
        // Member cua ZSET cung phai la hash, khong chi rieng key.
        assertThat(indexMembers.iterator().next()).hasSize(64).doesNotContain("token-that");
    }

    @Test
    void save_datTtlChoMoiKey() {
        store.save("token-ttl", "u-ttl", TTL);

        Set<String> members = redis.opsForZSet().range(RedisKey.refreshByUser("u-ttl"), 0, -1);
        String tokenHash = members.iterator().next();

        assertThat(redis.getExpire(RedisKey.refresh(tokenHash))).isPositive();
        assertThat(redis.getExpire(RedisKey.refreshByUser("u-ttl"))).isPositive();
    }

    @Test
    void claim_lanDauTraVeChuSoHuu_lanHaiBaoReplay() {
        store.save("token-xoay", "u2", TTL);

        var lanDau = store.claim("token-xoay");
        assertThat(lanDau.status()).isEqualTo(ClaimStatus.CLAIMED);
        assertThat(lanDau.userId()).isEqualTo("u2");

        // Lan hai voi dung token do: phat hien dung lai, khong phai "khong tim thay".
        var lanHai = store.claim("token-xoay");
        assertThat(lanHai.status()).isEqualTo(ClaimStatus.REPLAY);
        assertThat(lanHai.userId()).isEqualTo("u2");
    }

    @Test
    void claim_tokenKhongTonTai_traVeNone() {
        var ketQua = store.claim("chua-tung-ton-tai");

        assertThat(ketQua.status()).isEqualTo(ClaimStatus.NONE);
        assertThat(ketQua.userId()).isNull();
    }

    @Test
    void save_giuToiDa5TokenMoiNhatChoMotUser() {
        for (int i = 1; i <= 7; i++) {
            store.save("thiet-bi-" + i, "u3", TTL);
        }

        Set<String> members = redis.opsForZSet().range(RedisKey.refreshByUser("u3"), 0, -1);
        assertThat(members).hasSize(5);

        // Token bi day ra phai bi xoa HAN, khong chi bi go khoi index - neu chi go khoi
        // index thi chung van doi duoc token moi cho den het TTL.
        // Khong assert *token nao* bi day ra: khi hai lan save cach nhau duoi 1ms thi
        // score bang nhau va thu tu do Redis quyet dinh.
        assertThat(store.claim("thiet-bi-7").status()).isEqualTo(ClaimStatus.CLAIMED);

        long conSong = 0;
        for (int i = 1; i <= 6; i++) {
            if (store.claim("thiet-bi-" + i).status() == ClaimStatus.CLAIMED) {
                conSong++;
            }
        }
        assertThat(conSong).isEqualTo(4);
    }

    @Test
    void deleteAllByUserId_xoaCaTokenVaDauVetDaDung() {
        store.save("token-a", "u4", TTL);
        store.save("token-b", "u4", TTL);
        store.claim("token-a");

        store.deleteAllByUserId("u4");

        assertThat(store.claim("token-b").status()).isEqualTo(ClaimStatus.NONE);
        // Dau vet "da dung" cung phai bi don, neu khong mot lan replay nua se kich
        // hoat thu hoi lan thu hai vo nghia.
        assertThat(store.claim("token-a").status()).isEqualTo(ClaimStatus.NONE);
        assertThat(redis.hasKey(RedisKey.refreshByUser("u4"))).isFalse();
    }

    @Test
    void save_khongDungChungKeyGiuaHaiUser() {
        store.save("token-chung", "u5", TTL);
        store.save("token-chung", "u6", TTL);

        // Cung gia tri token => cung hash => key sau de len key truoc. Test nay ghi
        // lai hanh vi do: token sinh tu UUID nen thuc te khong bao gio trung.
        assertThat(store.claim("token-chung").userId()).isEqualTo("u6");
        assertThat(redis.opsForZSet().size(RedisKey.refreshByUser("u5"))).isEqualTo(1L);
    }

    @Test
    void save_giuToiDa5_khongAnhHuongUserKhac() {
        for (int i = 1; i <= 6; i++) {
            store.save("u7-token-" + i, "u7", TTL);
        }
        store.save("u8-token", "u8", TTL);

        assertThat(redis.opsForZSet().size(RedisKey.refreshByUser("u7"))).isEqualTo(5L);
        // Tran 5 token ap dung TUNG user, khong phai toan he thong.
        assertThat(store.claim("u8-token").status()).isEqualTo(ClaimStatus.CLAIMED);
    }
}
