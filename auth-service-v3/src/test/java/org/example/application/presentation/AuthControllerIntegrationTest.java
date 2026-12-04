package org.example.application.presentation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.example.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthControllerIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
    @TempDir
    static Path keys;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);
        registry.add("JWT_KEY_FILE", () -> keys.resolve("signing.jwk").toString());
    }

    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired StringRedisTemplate cache;

    @Test
    void registrationPersistsPasswordHashAndRejectsDuplicate() {
        var body = Map.of("username", "register_it", "password", "password123", "role", "ADMIN");
        assertEquals(HttpStatus.OK, http.postForEntity("/api/auth/register", body, String.class).getStatusCode());
        var saved = users.findByUsername("register_it").orElseThrow();
        assertEquals("USER", saved.getRole());
        assertTrue(passwords.matches("password123", saved.getPassword()));
        assertEquals(HttpStatus.CONFLICT, http.postForEntity("/api/auth/register", body, String.class).getStatusCode());
    }

    @Test
    void loginIssuesSignedTokenAndPublicKeyContainsNoPrivatePart() {
        var credentials = Map.of("username", "login_it", "password", "password123");
        assertEquals(HttpStatus.OK, http.postForEntity("/api/auth/register", credentials, String.class).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
            http.postForEntity("/api/auth/login", Map.of("username", "login_it", "password", "wrong"), String.class).getStatusCode());
        var token = http.postForEntity("/api/auth/login", credentials, String.class);
        assertEquals(HttpStatus.OK, token.getStatusCode());
        assertEquals(3, token.getBody().split("\\.").length);
        String jwks = http.getForObject("/.well-known/jwks.json", String.class);
        assertTrue(jwks.contains("\"kty\":\"RSA\""));
        assertFalse(jwks.contains("\"d\":"));
        assertTrue(Files.exists(keys.resolve("signing.jwk")));
    }

    @Test
    void cacheUsesRedisWithExpirationAndNoPassword() {
        var service = new org.example.infrastructure.UserCacheService(cache, new com.fasterxml.jackson.databind.ObjectMapper());
        var profile = new org.example.application.AuthService.Profile(12345, "cache_it", "USER");
        service.put(profile);
        assertEquals(profile, service.get(12345).orElseThrow());
        assertTrue(cache.getExpire("profile:v1:12345") > 0);
        assertFalse(cache.opsForValue().get("profile:v1:12345").contains("password"));
        assertEquals(HttpStatus.UNAUTHORIZED, http.getForEntity("/api/auth/me", String.class).getStatusCode());
    }
}
