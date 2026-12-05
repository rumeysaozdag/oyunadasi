package com.oyunadasi.websocket;

import com.oyunadasi.dto.GameDtos.GameSessionViewDto;
import com.oyunadasi.dto.RoomEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class RoomEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public RoomEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(String roomCode, RoomEvent event) {
        messagingTemplate.convertAndSend("/topic/rooms/" + roomCode, event);
    }

    public void publishPrivateGameView(Long userId, String roomCode, GameSessionViewDto view) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(userId),
                "/queue/game/" + roomCode,
                view
        );
    }
}
