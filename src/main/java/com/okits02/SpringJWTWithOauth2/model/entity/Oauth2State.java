package com.okits02.SpringJWTWithOauth2.model.entity;

import java.io.Serializable;
import java.time.Instant;

import com.okits02.SpringJWTWithOauth2.enums.AuthProvide;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Ban ghi mot lan cho tham so {@code state} cua luong OAuth2.
 *
 * <p>Khac {@link RefreshToken} va {@link OneTimePassword}, lop nay KHONG
 * dung {@code @RedisHash}. Hai ly do:
 *
 * <ul>
 *   <li>{@code @RedisHash} luu duoi kieu Redis HASH, nen khong dung duoc
 *       {@code GETDEL}. Doc-roi-xoa phai thanh hai lenh, va khe ho giua hai
 *       lenh do chinh la replay ma {@code state} phai chan. Luu thanh mot
 *       key kieu string (JSON) thi
 *       {@code opsForValue().getAndDelete(key)} la mot lenh duy nhat.
 *   <li>Project chua co {@code @EnableKeyspaceEvents}, nen voi
 *       {@code @RedisHash} + {@code @TimeToLive} thi SET chua id cua
 *       keyspace khong bao gio duoc don khi key chinh het TTL.
 * </ul>
 *
 * <p>Gia tri {@code state} la KEY trong Redis
 * ({@code oauth2:state:<state>}), nen khong luu lai trong doi tuong nay -
 * tranh hai nguon su that cho cung mot gia tri.
 *
 * <p>TTL dat luc ghi: {@code set(key, value, Duration.ofMinutes(10))}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Oauth2State implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * Provider da cap state nay. Phai doi chieu voi provider cua request
     * callback: chan viec lay state cua luong Google dem dung cho luong
     * Facebook.
     */
    AuthProvide provider;

    /**
     * Chong replay o tang id_token. Sinh cung luc voi state, dua vao URL
     * authorize, roi so voi claim {@code nonce} trong id_token. Bat buoc
     * khi lam Apple (khong co endpoint /userinfo, moi thong tin nam trong
     * id_token).
     */
    String nonce;

    /**
     * Trang can quay ve sau khi dang nhap xong.
     *
     * <p>Luu o day chu khong nhung vao {@code state} trong URL: gia tri
     * trong URL do client kiem soat, nhung vao do la mo ra open-redirect.
     * Server validate theo whitelist truoc khi ghi vao ban ghi nay.
     */
    String redirectAfterLogin;

    /** De dieu tra khi can; TTL cua Redis moi la thu quyet dinh han dung. */
    Instant createdAt;
}
