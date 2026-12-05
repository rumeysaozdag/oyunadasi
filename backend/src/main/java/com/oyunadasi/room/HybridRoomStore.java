package com.oyunadasi.room;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class HybridRoomStore implements RoomStore {

    private static final String KEY_PREFIX = "oyunadasi:room:";
    private static final Duration ROOM_TTL = Duration.ofHours(6);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean memoryOnly;
    private final ConcurrentHashMap<String, RoomState> fallbackStore = new ConcurrentHashMap<>();

    public HybridRoomStore(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${oyunadasi.room-store.mode:hybrid}") String mode
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.memoryOnly = "memory".equalsIgnoreCase(mode);
    }

    @Override
    public Optional<RoomState> findByCode(String roomCode) {
        if (!memoryOnly) {
            try {
                String json = redisTemplate.opsForValue().get(KEY_PREFIX + roomCode);
                if (json != null) {
                    return Optional.of(objectMapper.readValue(json, RoomState.class));
                }
            } catch (Exception ignored) {
                // Redis erişilemezse bellek içi depoya düş
            }
        }
        return Optional.ofNullable(fallbackStore.get(roomCode));
    }

    @Override
    public void save(RoomState roomState) {
        fallbackStore.put(roomState.getRoomCode(), roomState);
        if (!memoryOnly) {
            try {
                String json = objectMapper.writeValueAsString(roomState);
                redisTemplate.opsForValue().set(KEY_PREFIX + roomState.getRoomCode(), json, ROOM_TTL);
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
                // Redis erişilemezse sessizce devam et
            }
        }
    }

    @Override
    public boolean exists(String roomCode) {
        if (!memoryOnly) {
            try {
                Boolean exists = redisTemplate.hasKey(KEY_PREFIX + roomCode);
                if (Boolean.TRUE.equals(exists)) {
                    return true;
                }
            } catch (Exception ignored) {
                // Redis erişilemezse bellek içi depoya düş
            }
        }
        return fallbackStore.containsKey(roomCode);
    }
}
