package com.okits02.SpringJWTWithOauth2.exception;

import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.okits02.SpringJWTWithOauth2.dto.response.ApiResponse;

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
     * Vi pham unique constraint o tang DB (user_name / email / phone).
     *
     * <p>Khong co handler nay thi moi truong hop trung se roi xuong
     * {@link #handlingRuntimeException} va tra 400 "Uncategorized error".
     */
    @ExceptionHandler(value = DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<Void>> handlingDataIntegrityViolation(DataIntegrityViolationException e) {
        log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(ErrorCode.USER_EXISTS.getCode());
        apiResponse.setMessage(ErrorCode.USER_EXISTS.getMessage());
        return ResponseEntity.status(ErrorCode.USER_EXISTS.getStatus()).body(apiResponse);
    }

    /** Body khong parse duoc (JSON sai cu phap, sai kieu du lieu). */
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
                // enumKey khong phai ten hang trong ErrorCode (vd message mac dinh cua @NotBlank).
                // Giu ErrorCode.INVALID_KEY nhung tra ve message that de client con debug duoc.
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

    private ResponseEntity<ApiResponse<Void>> build(ErrorCode errorCode, String message) {
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setCode(errorCode.getCode());
        apiResponse.setMessage(message);
        return ResponseEntity.badRequest().body(apiResponse);
    }
}
