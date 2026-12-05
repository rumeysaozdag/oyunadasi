package com.oyunadasi.controller;

import com.oyunadasi.dto.RoomDtos.ReadyRequest;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.RoomService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class RoomWsController {

    public record ChatMessagePayload(String text) {}

    private final RoomService roomService;

    public RoomWsController(RoomService roomService) {
        this.roomService = roomService;
    }

    @MessageMapping("/rooms/{code}/sync")
    public void syncConnection(@DestinationVariable String code, Principal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user != null) {
            roomService.markPlayerConnection(user.userId(), code, true);
        }
    }

    @MessageMapping("/rooms/{code}/ready")
    public void updateReady(
            @DestinationVariable String code,
            @Payload ReadyRequest payload,
            Principal principal
    ) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user != null && payload != null) {
            roomService.setReady(user.userId(), code, payload.ready());
        }
    }

    @MessageMapping("/rooms/{code}/chat")
    public void sendChat(
            @DestinationVariable String code,
            @Payload ChatMessagePayload payload,
            Principal principal
    ) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user != null && payload != null) {
            roomService.sendLobbyChat(user.userId(), code, payload.text());
        }
    }
}
