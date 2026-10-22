package com.okits02.SpringJWTWithOauth2;

import org.junit.jupiter.api.Test;

import com.okits02.SpringJWTWithOauth2.integration.BaseIntegrationTest;

/**
 * Smoke test: xac nhan Spring context khoi dong duoc.
 *
 * <p>Ke thua {@link BaseIntegrationTest} de dung MySQL/Redis cua Testcontainers
 * va profile "test"; neu khong no se doc {@code .env} va tim host "db" - host
 * chi ton tai ben trong mang docker-compose.
 */
class SpringJwtWithOauth2ApplicationTests extends BaseIntegrationTest {

    @Test
    void contextLoads() {}
}
