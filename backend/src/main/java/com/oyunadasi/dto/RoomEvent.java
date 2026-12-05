package com.oyunadasi.dto;

import com.oyunadasi.dto.RoomDtos.RoomDto;

import java.time.Instant;

public record RoomEvent(
        String type,
        String roomCode,
        Long actorUserId,
        String actorUsername,
        String message,
        RoomDto room,
        Object payload,
        Instant timestamp
) {
    public static RoomEvent of(
            String type,
            String roomCode,
            Long actorUserId,
            String actorUsername,
            String message,
            RoomDto room
    ) {
        return new RoomEvent(type, roomCode, actorUserId, actorUsername, message, room, null, Instant.now());
    }

    public static RoomEvent withPayload(
            String type,
            String roomCode,
            Long actorUserId,
            String actorUsername,
            String message,
            RoomDto room,
            Object payload
    ) {
        return new RoomEvent(type, roomCode, actorUserId, actorUsername, message, room, payload, Instant.now());
    }
}
