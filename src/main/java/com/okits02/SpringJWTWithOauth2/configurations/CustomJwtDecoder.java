package com.okits02.SpringJWTWithOauth2.configurations;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import com.okits02.SpringJWTWithOauth2.repository.InvalidatedTokenRepository;

/**
 * Decoder cho oauth2ResourceServer.
 *
 * <p>Truoc day method nay goi {@code jwtService.introSpect(...)} (tu verify chu ky
 * bang Nimbus) roi goi tiep {@code nimbusJwtDecoder.decode(token)} - chu ky bi
 * verify HAI lan cho moi request. Gio chi con mot lan: {@link NimbusJwtDecoder}
 * lo chu ky va {@code exp}, lop nay chi them phan Spring Security khong biet la
 * blacklist {@code jti}.
 *
 * <p>Decoder duoc tao trong constructor. Ban cu khoi tao lazy tren mot field
 * khong {@code volatile}, nen hai request dong thoi co the tao hai instance.
 */
@Component
public class CustomJwtDecoder implements JwtDecoder {

    private final NimbusJwtDecoder nimbusJwtDecoder;

    private final InvalidatedTokenRepository invalidatedTokenRepository;

    public CustomJwtDecoder(
            @Value("${app.jwt.signerKey}") String jwtSignerKey, InvalidatedTokenRepository invalidatedTokenRepository) {
        this.invalidatedTokenRepository = invalidatedTokenRepository;
        this.nimbusJwtDecoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(jwtSignerKey.getBytes(), "HS512"))
                .macAlgorithm(MacAlgorithm.HS512)
                .build();
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        Jwt jwt = nimbusJwtDecoder.decode(token);

        String jti = jwt.getId();
        if (jti == null || invalidatedTokenRepository.existsById(jti)) {
            throw new JwtException("Token da bi thu hoi");
        }
        return jwt;
    }
}
