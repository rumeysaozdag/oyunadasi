package com.oyunadasi.repository;

import com.oyunadasi.entity.GameType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameTypeRepository extends JpaRepository<GameType, Long> {
    List<GameType> findByActiveTrueOrderByIdAsc();
    Optional<GameType> findByCode(String code);
}
