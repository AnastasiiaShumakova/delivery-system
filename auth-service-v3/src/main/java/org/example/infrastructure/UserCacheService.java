package org.example.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.example.application.AuthPorts.Profiles;
import org.example.application.AuthService.Profile;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class UserCacheService implements Profiles {
    private static final String PREFIX = "profile:v1:";
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    public UserCacheService(StringRedisTemplate redis, ObjectMapper json) {
        this.redis = redis;
        this.json = json;
    }

    public Optional<Profile> get(long userId) {
        try {
            String value = redis.opsForValue().get(PREFIX + userId);
            return value == null ? Optional.empty() : Optional.of(json.readValue(value, Profile.class));
        } catch (DataAccessException | JsonProcessingException e) {
            LoggerFactory.getLogger(getClass()).warn("Profile cache read failed for user {}", userId, e);
            return Optional.empty();
        }
    }

    public void put(Profile profile) {
        try {
            redis.opsForValue().set(PREFIX + profile.id(), json.writeValueAsString(profile), Duration.ofMinutes(10));
        } catch (DataAccessException | JsonProcessingException e) {
            LoggerFactory.getLogger(getClass()).warn("Profile cache write failed for user {}", profile.id(), e);
        }
    }
}
