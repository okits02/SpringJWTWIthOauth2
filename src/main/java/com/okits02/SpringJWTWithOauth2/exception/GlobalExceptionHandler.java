package com.okits02.SpringJWTWithOauth2.exception;

import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.okits02.SpringJWTWithOauth2.model.dto.response.ApiResponse;

import jakarta.validation.ConstraintViolation;
import lombok.extern.slf4j.Slf4j;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String MIN_ATTRIBUTE = "min";
    private static final String MAX_ATTRIBUTE = "max";

    @ExceptionHandler(value = Exception.class)
    ResponseEntity<ApiResponse<Void>> handlingRuntimeException(Exception e) {
        log.error("Uncategorized exception", e);
        return build(ErrorCode.UNCATEGORIZED_EXCEPTION, ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage());
    }

    @ExceptionHandler(value = AppException.class)
    ResponseEntity<ApiResponse<Void>> handlingAppException(AppException e) {
        ErrorCode errorCode = e.getErrorCode();
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(errorCode.getCode());
        apiResponse.setMessage(errorCode.getMessage());
        return ResponseEntity.status(errorCode.getStatus()).body(apiResponse);
    }

    @ExceptionHandler(value = AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> handlingDeniedException(AccessDeniedException e) {
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(ErrorCode.UNAUTHORIZED.getCode());
        apiResponse.setMessage(ErrorCode.UNAUTHORIZED.getMessage());
        return ResponseEntity.status(ErrorCode.UNAUTHORIZED.getStatus()).body(apiResponse);
    }

    /**
     * Vi pham toan ven du lieu o tang DB: unique key, foreign key, NOT NULL, CHECK.
     *
     * <p>Khong co handler nay thi moi truong hop roi xuong
     * {@link #handlingRuntimeException}.
     */
    @ExceptionHandler(value = DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<Void>> handlingDataIntegrityViolation(DataIntegrityViolationException e) {
        log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());

        ErrorCode errorCode = resolveIntegrityError(e);
        if (errorCode == ErrorCode.UNCATEGORIZED_EXCEPTION) {
            // Khong map duoc: log ca stacktrace, neu khong thi mat han dau vet.
            log.error("Vi pham toan ven du lieu khong map duoc", e);
        }

        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(errorCode.getCode());
        apiResponse.setMessage(errorCode.getMessage());
        return ResponseEntity.status(errorCode.getStatus()).body(apiResponse);
    }

    private ErrorCode resolveIntegrityError(DataIntegrityViolationException e) {
        ConstraintViolationException cve = findConstraintViolation(e);
        if (cve == null) {
            return ErrorCode.UNCATEGORIZED_EXCEPTION;
        }
        return switch (cve.getKind()) {
            case UNIQUE -> mapUniqueConstraint(cve.getConstraintName());
            case FOREIGN_KEY -> ErrorCode.INVALID_KEY;
            case NOT_NULL, CHECK, OTHER -> ErrorCode.UNCATEGORIZED_EXCEPTION;
        };
    }

    private ConstraintViolationException findConstraintViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException found) {
                return found;
            }
        }
        return null;
    }

    private ErrorCode mapUniqueConstraint(String constraintName) {
        if (constraintName == null) {
            return ErrorCode.DUPLICATE_RESOURCE;
        }
        String name = constraintName.toLowerCase(Locale.ROOT);

        if (name.contains("uk_users_user_name")) return ErrorCode.USER_NAME_EXISTS;
        if (name.contains("uk_users_email")) return ErrorCode.EMAIL_EXISTS;
        if (name.contains("uk_users_phone")) return ErrorCode.PHONE_EXISTS;
        if (name.contains("role.primary")) return ErrorCode.ROLE_EXISTS;
        if (name.contains("permission.primary")) return ErrorCode.PERMISSION_EXISTS;

        return ErrorCode.DUPLICATE_RESOURCE;
    }

    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    ResponseEntity<ApiResponse<Void>> handlingNotReadable(HttpMessageNotReadableException e) {
        log.warn("Malformed request body: {}", e.getMessage());
        return build(ErrorCode.INVALID_KEY, "Request body is malformed or has an invalid value");
    }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String enumKey = (fieldError != null) ? fieldError.getDefaultMessage() : null;

        ErrorCode errorCode = ErrorCode.INVALID_KEY;
        String message = (enumKey != null) ? enumKey : ErrorCode.INVALID_KEY.getMessage();

        if (enumKey != null) {
            try {
                errorCode = ErrorCode.valueOf(enumKey);
                message = mapAttribute(errorCode.getMessage(), resolveAttributes(e));
            } catch (IllegalArgumentException ex) {
                String field = (fieldError != null) ? fieldError.getField() : "request";
                message = field + ": " + enumKey;
            }
        }

        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(errorCode.getCode());
        apiResponse.setMessage(message);
        return ResponseEntity.badRequest().body(apiResponse);
    }

    /**
     * Lay cac thuoc tinh cua constraint ({@code min}, {@code max}) de thay vao placeholder.
     * Tra ve {@code null} khi loi khong den tu bean validation.
     */
    private Map<String, Object> resolveAttributes(MethodArgumentNotValidException e) {
        try {
            ConstraintViolation<?> violation =
                    e.getBindingResult().getAllErrors().getFirst().unwrap(ConstraintViolation.class);
            return violation.getConstraintDescriptor().getAttributes();
        } catch (IllegalArgumentException | NoSuchElementException ex) {
            return null;
        }
    }

    private String mapAttribute(String message, Map<String, Object> attributes) {
        if (attributes == null) {
            return message;
        }
        String minValue = String.valueOf(attributes.get(MIN_ATTRIBUTE));
        String maxValue = String.valueOf(attributes.get(MAX_ATTRIBUTE));
        return message.replace("{" + MIN_ATTRIBUTE + "}", minValue).replace("{" + MAX_ATTRIBUTE + "}", maxValue);
    }

    /**
     * Dong goi {@link ApiResponse} va tra ve dung HTTP status cua {@link ErrorCode}.
     *
     * <p>Truoc day ham nay hardcode {@code badRequest()} nen moi loi di qua day deu
     * tra 400, ke ca {@code UNCATEGORIZED_EXCEPTION} (da khai bao
     * {@code INTERNAL_SERVER_ERROR}). Hau qua: monitoring va retry logic phan biet
     * 4xx voi 5xx, loi server bi dem thanh loi client nen khong bao gio canh bao.
     */
    private ResponseEntity<ApiResponse<Void>> build(ErrorCode errorCode, String message) {
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(errorCode.getCode());
        apiResponse.setMessage(message);
        return ResponseEntity.status(errorCode.getStatus()).body(apiResponse);
    }
}
