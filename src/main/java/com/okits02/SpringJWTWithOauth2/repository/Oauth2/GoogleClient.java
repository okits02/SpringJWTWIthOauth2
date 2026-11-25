package com.okits02.SpringJWTWithOauth2.repository.Oauth2;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.okits02.SpringJWTWithOauth2.model.dto.response.Oauth2GoogleResponse;

@FeignClient(name = "oauth2-google", url = "https://oauth2.googleapis.com")
public interface GoogleClient {
    @PostMapping(value = "/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    Oauth2GoogleResponse exchangeToken(@RequestBody MultiValueMap<String, String> from);
}
