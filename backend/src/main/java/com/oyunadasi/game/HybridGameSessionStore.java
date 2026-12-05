package com.oyunadasi.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class HybridGameSessionStore implements GameSessionStore {

    private static final String KEY_PREFIX = "oyunadasi:game:";
    private static final Duration SESSION_TTL = Duration.ofHours(6);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean memoryOnly;
    private final ConcurrentHashMap<String, GameSessionState> fallbackStore = new ConcurrentHashMap<>();

    public HybridGameSessionStore(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${oyunadasi.room-store.mode:hybrid}") String mode
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.memoryOnly = "memory".equalsIgnoreCase(mode);
    }

    @Override
    public Optional<GameSessionState> findByRoomCode(String roomCode) {
        if (!memoryOnly) {
            try {
                String json = redisTemplate.opsForValue().get(KEY_PREFIX + roomCode);
                if (json != null) {
                    return Optional.of(objectMapper.readValue(json, GameSessionState.class));
                }
            } catch (Exception ignored) {
                // Redis erişilemezse bellek içi depoya düş
            }
        }
        return Optional.ofNullable(fallbackStore.get(roomCode));
    }

    @Override
    public void save(GameSessionState session) {
        fallbackStore.put(session.getRoomCode(), session);
        if (!memoryOnly) {
            try {
                String json = objectMapper.writeValueAsString(session);
                redisTemplate.opsForValue().set(KEY_PREFIX + session.getRoomCode(), json, SESSION_TTL);
            } catch (Exception ignored) {
                // Redis erişilemezse bellek içi kayıt korunur
            }
        }
    }

    @Override
    public void delete(String roomCode) {
        fallbackStore.remove(roomCode);
        if (!memoryOnly) {
            try {
                redisTemplate.delete(KEY_PREFIX + roomCode);
            } catch (Exception ignored) {
                // Sessizce yoksay
            }
        }
    }
}
