package com.oyunadasi.controller;

import com.oyunadasi.dto.GameDtos.GameActionRequest;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.GameSessionService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class GameWsController {

    private final GameSessionService gameSessionService;

    public GameWsController(GameSessionService gameSessionService) {
        this.gameSessionService = gameSessionService;
    }

    @MessageMapping("/games/{code}/action")
    public void handleAction(
            @DestinationVariable String code,
            @Payload GameActionRequest request,
            Principal principal
    ) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user != null && request != null) {
            gameSessionService.submitAction(code, user.userId(), request.actionType(), request.payload());
        }
    }
}
