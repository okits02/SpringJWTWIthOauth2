package com.okits02.SpringJWTWithOauth2.model.dto.response;

import java.util.Set;

import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuthenticationResponse {
    Boolean authenticated;
    String token;
    String refreshToken;

    /** So GIAY access token con song, theo RFC 6749 muc 5.1 (khong phai millisecond). */
    Long expiresIn;

    Set<RoleDTO> roles;
}
