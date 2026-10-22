package com.okits02.SpringJWTWithOauth2.unitest.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;

class ErrorCodeTest {

    @Test
    @DisplayName("Moi ErrorCode phai co ma so duy nhat")
    void codes_areUnique() {
        Map<Integer, Long> duplicates = Arrays.stream(ErrorCode.values())
                .collect(Collectors.groupingBy(ErrorCode::getCode, Collectors.counting()))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(duplicates)
                .as("Cac ma bi dung lai boi nhieu hon mot ErrorCode")
                .isEmpty();
    }

    @Test
    @DisplayName("Moi ErrorCode phai co message va status")
    void metadata_isPresent() {
        for (ErrorCode errorCode : ErrorCode.values()) {
            assertThat(errorCode.getMessage())
                    .as("message cua %s", errorCode.name())
                    .isNotBlank();
            assertThat(errorCode.getStatus())
                    .as("status cua %s", errorCode.name())
                    .isNotNull();
        }
    }
}
