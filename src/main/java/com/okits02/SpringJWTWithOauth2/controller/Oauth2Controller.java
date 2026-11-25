package com.okits02.SpringJWTWithOauth2.controller;

import org.springframework.web.bind.annotation.*;

import com.okits02.SpringJWTWithOauth2.model.dto.response.ApiResponse;
import com.okits02.SpringJWTWithOauth2.model.dto.response.AuthenticationResponse;
import com.okits02.SpringJWTWithOauth2.service.Oauth2Service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/auth/oauth2")
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Oauth2Controller {
    Oauth2Service oauth2Service;

    @PostMapping("/{provider}")
    ApiResponse<AuthenticationResponse> oauth2Authentication(
            @PathVariable String provider, @RequestParam("code") String code) {
        return ApiResponse.<AuthenticationResponse>builder()
                .result(oauth2Service.oauth2Authentication(code, provider))
                .build();
    }
}
