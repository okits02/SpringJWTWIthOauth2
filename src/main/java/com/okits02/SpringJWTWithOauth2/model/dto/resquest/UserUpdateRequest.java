package com.okits02.SpringJWTWithOauth2.model.dto.resquest;

import java.time.LocalDate;
import java.util.Set;

import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;
import com.okits02.SpringJWTWithOauth2.validator.RegexConstraint;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
    @Size(max = 254, message = "INVALID_EMAIL")
    @Email(regexp = "^[^@\\s]+@[^@\\s\\[\\]]+\\.[^@\\s.\\[\\]]{2,}$", message = "INVALID_EMAIL")
    String email;

    @NotBlank
    @RegexConstraint(min = 9, max = 10, pattern = "^(03|05|07|08|09)\\d+$", message = "INVALID_PHONE")
    String phone;

    String firstName;
    String lastName;
    LocalDate dob;

    @Valid
    Set<RoleDTO> roles;
}
