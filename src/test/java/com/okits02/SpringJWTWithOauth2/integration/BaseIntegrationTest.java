package com.okits02.SpringJWTWithOauth2.integration;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
public abstract class BaseIntegrationTest {

    private static final DockerImageName REDIS_IMAGE = DockerImageName.parse("redis:7.2-alpine");

    static final MySQLContainer<?> MYSQL_CONTAINER = new MySQLContainer<>("mysql:8.0.36")
            .withDatabaseName("identity_test")
            .withUsername("test_user")
            .withPassword("test_pass");

    static final GenericContainer<?> REDIS_CONTAINER = new GenericContainer<>(REDIS_IMAGE).withExposedPorts(6379);

    static {
        MYSQL_CONTAINER.start();
        REDIS_CONTAINER.start();
    }

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL_CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL_CONTAINER::getUsername);
        registry.add("spring.datasource.password", MYSQL_CONTAINER::getPassword);

        registry.add("spring.data.redis.host", REDIS_CONTAINER::getHost);
        registry.add("spring.data.redis.port", () -> REDIS_CONTAINER.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
    }

    private static final AtomicInteger PHONE_SEQUENCE = new AtomicInteger();

    /**
     * Sinh so dien thoai duy nhat cho moi user tao ra trong test.
     *
     * <p>Cot {@code users.phone} co unique constraint ({@code uk_users_phone}), va cac
     * test class dung chung mot Spring context + mot MySQL container, nen phone hardcode
     * se va cham giua cac test. Bo dem nam o lop cha de duy nhat tren toan JVM.
     *
     * <p>Dinh dang: 10 chu so, bat dau "09" de thoa {@code ^(03|05|07|08|09)\d+$}.
     */
    protected static String nextPhone() {
        return String.format("09%08d", PHONE_SEQUENCE.incrementAndGet());
    }
}
