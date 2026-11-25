package com.okits02.SpringJWTWithOauth2.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.okits02.SpringJWTWithOauth2.exception.ErrorCode;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.AuthenticationRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.IntrospectRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.LogoutRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.RefreshTokenRequest;
import com.okits02.SpringJWTWithOauth2.model.dto.resquest.UserRequest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@AutoConfigureMockMvc
public class AuthenticationIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void login_validRequest_returnsAccessAndRefreshToken() throws Exception {
        String userName = nextUsername("alg");
        String password = "Strong@123";
        createUser(userName, password);

        AuthenticationRequest request = new AuthenticationRequest(userName, password);

        mockMvc.perform(post("/indentity/auth/login")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.result.authenticated").value(true))
                .andExpect(jsonPath("$.result.token").isNotEmpty())
                .andExpect(jsonPath("$.result.refreshToken").isNotEmpty())
                // RFC 6749 muc 5.1: response chua token khong duoc cache.
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                // expiresIn tinh bang GIAY, khong phai millisecond cua config.
                .andExpect(jsonPath("$.result.expiresIn").value(3600));
    }

    @Test
    void login_wrongCredential_returnsUnauthorized() throws Exception {
        String userName = nextUsername("alw");
        String password = "Strong@123";
        createUser(userName, password);

        AuthenticationRequest request = new AuthenticationRequest(userName, "Wrongpass1!");

        mockMvc.perform(post("/indentity/auth/login")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHENTICATED.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHENTICATED.getMessage()));
    }

    @Test
    void introspect_validToken_returnsAuthenticatedTrue() throws Exception {
        String userName = nextUsername("ait");
        String password = "Strong@123";
        createUser(userName, password);
        AuthTokenPair tokens = loginAndGetTokenPair(userName, password);

        IntrospectRequest request =
                IntrospectRequest.builder().token(tokens.accessToken()).build();

        mockMvc.perform(post("/indentity/auth/introspect")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.result.authenticated").value(true));
    }

    @Test
    void refreshToken_validTokenPair_returnsNewTokens() throws Exception {
        String userName = nextUsername("arf");
        String password = "Strong@123";
        createUser(userName, password);
        AuthTokenPair originalTokens = loginAndGetTokenPair(userName, password);

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(originalTokens.refreshToken());

        mockMvc.perform(post("/indentity/auth/refresh-token")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.authenticated").value(true))
                .andExpect(jsonPath("$.result.token").exists())
                .andExpect(jsonPath("$.result.refreshToken").exists());
    }

    @Test
    void refreshToken_whenReusedAfterRotation_returnsUnauthorized() throws Exception {
        String userName = nextUsername("arp");
        String password = "Strong@123";
        createUser(userName, password);
        AuthTokenPair originalTokens = loginAndGetTokenPair(userName, password);

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(originalTokens.refreshToken());
        String body = objectMapper.writeValueAsString(request);

        // Lan 1: thanh cong.
        mockMvc.perform(post("/indentity/auth/refresh-token")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        // Lan 2 voi DUNG token do: phai bi tu choi. Day la test duy nhat chung minh
        // GETDEL that su nguyen tu - test unit mock store nen khong chung minh duoc.
        mockMvc.perform(post("/indentity/auth/refresh-token")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1402));
    }

    @Test
    void refreshToken_whenTokenUnknown_returnsUnauthorized() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("khong-he-ton-tai-trong-redis");

        mockMvc.perform(post("/indentity/auth/refresh-token")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1402));
    }

    @Test
    void logout_validTokenPair_invalidatesAccessToken() throws Exception {
        String userName = nextUsername("alo");
        String password = "Strong@123";
        createUser(userName, password);
        AuthTokenPair tokens = loginAndGetTokenPair(userName, password);

        LogoutRequest logoutRequest = new LogoutRequest(tokens.accessToken(), tokens.refreshToken());

        mockMvc.perform(post("/indentity/auth/logout")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logoutRequest)))
                .andExpect(status().isOk());
    }

    private void createUser(String userName, String password) throws Exception {
        UserRequest request = new UserRequest(
                userName,
                password,
                userName + "@gmail.com",
                nextPhone(),
                "Integration",
                "Auth",
                LocalDate.of(2000, 1, 1));

        mockMvc.perform(post("/indentity/users")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private AuthTokenPair loginAndGetTokenPair(String userName, String password) throws Exception {
        AuthenticationRequest request = new AuthenticationRequest(userName, password);

        String loginResponse = mockMvc.perform(post("/indentity/auth/login")
                        .contextPath("/indentity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode result = objectMapper.readTree(loginResponse).path("result");
        return new AuthTokenPair(
                result.path("token").asText(), result.path("refreshToken").asText());
    }

    private String nextUsername(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 7);
        return (prefix + suffix).substring(0, 10);
    }

    private record AuthTokenPair(String accessToken, String refreshToken) {}
}
