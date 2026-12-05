package com.oyunadasi.websocket;

import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.RoomService;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebSocketEventListener {

    private static final Pattern ROOM_TOPIC_PATTERN = Pattern.compile(
            "^/topic/rooms/([A-Z0-9]{4,16})(?:/.*)?$",
            Pattern.CASE_INSENSITIVE
    );

    private final RoomPresenceTracker presenceTracker;
    private final RoomService roomService;

    public WebSocketEventListener(RoomPresenceTracker presenceTracker, RoomService roomService) {
        this.presenceTracker = presenceTracker;
        this.roomService = roomService;
    }

    @EventListener
    public void handleSessionSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        AuthenticatedUser user = AuthenticatedUser.from(accessor.getUser());
        String destination = accessor.getDestination();
        String sessionId = accessor.getSessionId();
        if (user == null || destination == null || sessionId == null) {
            return;
        }

        Matcher matcher = ROOM_TOPIC_PATTERN.matcher(destination.trim());
        if (matcher.matches()) {
            String roomCode = matcher.group(1).toUpperCase(Locale.ROOT);
            presenceTracker.register(sessionId, user.userId(), roomCode);
            roomService.markPlayerConnection(user.userId(), roomCode, true);
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        var binding = presenceTracker.unregister(sessionId);
        if (binding == null) {
            return;
        }

        if (!presenceTracker.hasOtherActiveSession(binding.userId(), binding.roomCode())) {
            roomService.markPlayerConnection(binding.userId(), binding.roomCode(), false);
        }
    }
}
