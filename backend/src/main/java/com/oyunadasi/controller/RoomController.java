package com.oyunadasi.controller;

import com.oyunadasi.dto.RoomDtos.CreateRoomRequest;
import com.oyunadasi.dto.RoomDtos.LeaveRoomResponse;
import com.oyunadasi.dto.RoomDtos.ReadyRequest;
import com.oyunadasi.dto.RoomDtos.RoomDto;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    public ResponseEntity<RoomDto> createRoom(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateRoomRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.createRoom(principal.userId(), request));
    }

    @GetMapping("/{code}")
    public RoomDto getRoom(@PathVariable String code) {
        return roomService.getRoom(code);
    }

    @PostMapping("/{code}/join")
    public RoomDto joinRoom(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String code
    ) {
        return roomService.joinRoom(principal.userId(), code);
    }

    @PostMapping("/{code}/ready")
    public RoomDto setReady(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String code,
            @RequestBody ReadyRequest request
    ) {
        return roomService.setReady(principal.userId(), code, request.ready());
    }

    @PostMapping("/{code}/leave")
    public LeaveRoomResponse leaveRoom(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String code
    ) {
        return roomService.leaveRoom(principal.userId(), code);
    }

    @PostMapping("/{code}/start")
    public RoomDto startGame(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable String code
    ) {
        return roomService.startGame(principal.userId(), code);
    }
}
