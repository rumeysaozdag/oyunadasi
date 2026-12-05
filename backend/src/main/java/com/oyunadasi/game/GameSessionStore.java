package com.oyunadasi.game;

import java.util.Optional;

public interface GameSessionStore {
    Optional<GameSessionState> findByRoomCode(String roomCode);
    void save(GameSessionState session);
    void delete(String roomCode);
}
