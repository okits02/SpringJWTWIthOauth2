package com.okits02.SpringJWTWithOauth2.model.dto;

import com.okits02.SpringJWTWithOauth2.validator.RegexConstraint;

import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString(exclude = {"oldPassword", "newPassword"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChangePassDTO {

    @NotBlank
    String oldPassword;

    @NotBlank
    @RegexConstraint(
            min = 8,
            max = 20,
            pattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!]).*$",
            message = "INVALID_PASSWORD")
    String newPassword;
}
