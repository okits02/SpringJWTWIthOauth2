package com.okits02.SpringJWTWithOauth2.model.dto.response;

import java.time.LocalDate;
import java.util.Set;

import com.okits02.SpringJWTWithOauth2.model.dto.RoleDTO;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserResponse {
    String id;
    String userName;
    String email;
    String phone;
    String firstName;
    String lastName;
    LocalDate dob;
    Set<RoleDTO> roles;
}
