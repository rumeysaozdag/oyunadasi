package com.oyunadasi.websocket;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RoomPresenceTracker {

    public record SessionBinding(Long userId, String roomCode) {}

    private final Map<String, SessionBinding> sessionBindings = new ConcurrentHashMap<>();

    public void register(String sessionId, Long userId, String roomCode) {
        if (sessionId == null || userId == null || roomCode == null) {
            return;
        }
        sessionBindings.put(sessionId, new SessionBinding(userId, roomCode));
    }

    public SessionBinding unregister(String sessionId) {
        if (sessionId == null) {
            return null;
        }
        return sessionBindings.remove(sessionId);
    }

    public boolean hasOtherActiveSession(Long userId, String roomCode) {
        return sessionBindings.values().stream()
                .anyMatch(b -> b.userId().equals(userId) && b.roomCode().equals(roomCode));
    }
}
