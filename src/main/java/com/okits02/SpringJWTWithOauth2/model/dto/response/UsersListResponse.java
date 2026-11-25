package com.okits02.SpringJWTWithOauth2.model.dto.response;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UsersListResponse {
    String id;
    String userName;
    String email;
    String phone;
    String firstName;
    String lastName;
    LocalDate dob;

    @Builder.Default
    Set<String> roles = new LinkedHashSet<>();
}
