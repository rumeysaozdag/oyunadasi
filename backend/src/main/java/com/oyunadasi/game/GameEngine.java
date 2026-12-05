package com.oyunadasi.game;

import com.oyunadasi.room.RoomState;

import java.util.Map;

public interface GameEngine {

    String gameCode();

    GameSessionState initSession(RoomState room, Long matchId);

    GameSessionState handleAction(
            GameSessionState session,
            Long userId,
            String actionType,
            Map<String, Object> payload
    );

    Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId);
}
