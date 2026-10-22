package com.okits02.SpringJWTWithOauth2.dto.resquest;

import java.time.LocalDate;
import java.util.Set;

import com.okits02.SpringJWTWithOauth2.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.validator.RegexConstraint;

import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserUpdateRequest {
    @NotBlank
    @RegexConstraint(min = 6, max = 50, message = "INVALID_USERNAME")
    String username;

    @NotBlank
    @RegexConstraint(pattern = "^[A-Za-z0-9._%+-]+@gmail\\.com$", message = "INVALID_EMAIL")
    String email;

    @NotBlank
    @RegexConstraint(min = 9, max = 10, pattern = "^(03|05|07|08|09)\\d+$", message = "INVALID_PHONE")
    String phone;

    String firstName;
    String lastName;
    LocalDate dob;
    Set<RoleDTO> roles;
}
