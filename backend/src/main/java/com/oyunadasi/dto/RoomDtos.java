package com.oyunadasi.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class RoomDtos {

    private RoomDtos() {}

    public record CreateRoomRequest(
            @NotBlank(message = "Oyun kodu zorunludur.")
            String gameCode
    ) {}

    public record ReadyRequest(
            boolean ready
    ) {}

    public record RoomPlayerDto(
            Long userId,
            String username,
            String avatarId,
            boolean guest,
            boolean ready,
            boolean connected,
            boolean host
    ) {}

    public record RoomDto(
            String roomCode,
            String gameCode,
            String gameName,
            String category,
            int minPlayers,
            int maxPlayers,
            Long hostUserId,
            String status,
            Long matchId,
            String invitePath,
            List<RoomPlayerDto> players,
            Instant createdAt
    ) {}

    public record LeaveRoomResponse(
            String roomCode,
            boolean closed,
            RoomDto room
    ) {}
}
