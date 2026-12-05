package com.oyunadasi.repository;

import com.oyunadasi.entity.GameMatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GameMatchRepository extends JpaRepository<GameMatch, Long> {
    Optional<GameMatch> findByRoomCode(String roomCode);
}
