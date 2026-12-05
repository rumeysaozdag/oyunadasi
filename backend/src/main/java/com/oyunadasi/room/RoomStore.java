package com.oyunadasi.room;

import java.util.Optional;

public interface RoomStore {
    Optional<RoomState> findByCode(String roomCode);
    void save(RoomState roomState);
    void delete(String roomCode);
    boolean exists(String roomCode);
}
