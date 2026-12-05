package com.oyunadasi.game;

import com.oyunadasi.room.RoomState;

public record MatchStartedEvent(RoomState roomState, Long matchId) {
}
