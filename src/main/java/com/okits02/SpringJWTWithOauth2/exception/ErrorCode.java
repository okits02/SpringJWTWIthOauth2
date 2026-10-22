package com.okits02.SpringJWTWithOauth2.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import lombok.Getter;

/**
 * Ma loi nghiep vu.
 *
 * <p>Danh so theo dai de khong con trung lap:
 *
 * <ul>
 *   <li>1000-1099: chung / xac thuc / phan quyen
 *   <li>1100-1199: validation du lieu dau vao
 *   <li>1200-1299: user
 *   <li>1300-1399: role &amp; permission
 *   <li>1400-1499: token
 *   <li>1500-1599: OAuth2
 * </ul>
 *
 * <p>Moi ma phai la duy nhat - xem test {@code ErrorCodeTest}.
 */
@Getter
public enum ErrorCode {

    // --- 1000-1099: chung / xac thuc / phan quyen ---
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Invalid request payload", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1002, "Unauthenticated", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1003, "You do not have permission", HttpStatus.FORBIDDEN),

    // --- 1100-1199: validation ---
    INVALID_USERNAME(1101, "Username must have at lest {min} character", HttpStatus.BAD_REQUEST),
    INVALID_PASSWORD(
            1102,
            "Password must have at least one uppercase characters and at lest {min} character",
            HttpStatus.BAD_REQUEST),
    INVALID_EMAIL(1103, "Email is not valid", HttpStatus.BAD_REQUEST),
    INVALID_PHONE(1104, "Phone is not valid", HttpStatus.BAD_REQUEST),

    // --- 1200-1299: user ---
    USER_EXISTS(1201, "User name or email is already exists", HttpStatus.CONFLICT),
    USER_NOT_FOUND(1202, "User not found", HttpStatus.NOT_FOUND),

    // --- 1300-1399: role & permission ---
    ROLE_EXISTS(1301, "Role already exists", HttpStatus.CONFLICT),
    ROLE_NOT_FOUND(1302, "Role not found", HttpStatus.NOT_FOUND),
    PERMISSION_EXISTS(1303, "Permission already exists", HttpStatus.CONFLICT),
    PERMISSION_NOT_FOUND(1304, "Permission not found", HttpStatus.NOT_FOUND),

    // --- 1400-1499: token ---
    TOKEN_NOT_FOUND(1401, "Can't find token", HttpStatus.NOT_FOUND),
    REFRESH_TOKEN_NOT_FOUND(1402, "Can't find refresh token", HttpStatus.NOT_FOUND),

    // --- 1500-1599: OAuth2 ---
    OAUTH2_TOKEN_EXCHANGE_FAILED(1501, "Failed to exchange Google authorization code", HttpStatus.BAD_REQUEST),
    OAUTH2_USER_INFO_FAILED(1502, "Failed to fetch Google user info", HttpStatus.BAD_REQUEST),
    OAUTH2_INVALID_USER_INFO(1503, "Google user info is invalid", HttpStatus.BAD_REQUEST),
    ;

    private final int code;
    private final String message;
    private final HttpStatusCode status;

    ErrorCode(int code, String message, HttpStatusCode status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}
