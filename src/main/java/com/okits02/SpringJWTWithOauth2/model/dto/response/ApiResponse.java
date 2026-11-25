package com.okits02.SpringJWTWithOauth2.model.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApiResponse<T> {

    /**
     * Ma nghiep vu. Mac dinh 200 cho response thanh cong;
     * {@code GlobalExceptionHandler} ghi de bang {@code ErrorCode.getCode()} khi co loi.
     */
    @Builder.Default
    int code = 200;

    String message;

    T result;
}
