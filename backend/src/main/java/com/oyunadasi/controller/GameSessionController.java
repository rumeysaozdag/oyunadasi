package com.oyunadasi.controller;

import com.oyunadasi.dto.GameDtos.GameActionRequest;
import com.oyunadasi.dto.GameDtos.GameSessionViewDto;
import com.oyunadasi.dto.RoomDtos.RoomDto;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.GameSessionService;
import com.oyunadasi.service.RoomService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/games/sessions")
public class GameSessionController {

    private final GameSessionService gameSessionService;
    private final RoomService roomService;

    public GameSessionController(GameSessionService gameSessionService, RoomService roomService) {
        this.gameSessionService = gameSessionService;
        this.roomService = roomService;
    }

    @GetMapping("/{roomCode}")
    public GameSessionViewDto getState(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String roomCode
    ) {
        return gameSessionService.getSessionView(roomCode, principal.userId());
    }

    @PostMapping("/{roomCode}/action")
    public GameSessionViewDto submitAction(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String roomCode,
            @RequestBody GameActionRequest request
    ) {
        return gameSessionService.submitAction(
                roomCode,
                principal.userId(),
                request.actionType(),
                request.payload()
        );
    }

    @PostMapping("/{roomCode}/rematch")
    public RoomDto rematch(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String roomCode
    ) {
        return roomService.rematch(principal.userId(), roomCode);
    }
}
