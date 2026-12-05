package com.oyunadasi.repository;

import com.oyunadasi.entity.MatchParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface MatchParticipantRepository extends JpaRepository<MatchParticipant, Long> {
    List<MatchParticipant> findByMatchId(Long matchId);

    @Query("""
            SELECT mp FROM MatchParticipant mp
            JOIN FETCH mp.match m
            JOIN FETCH m.gameType
            WHERE mp.user.id = :userId
              AND m.status = 'FINISHED'
            ORDER BY m.endedAt DESC, mp.id DESC
            """)
    List<MatchParticipant> findFinishedHistoryByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT mp FROM MatchParticipant mp
            JOIN FETCH mp.user u
            JOIN FETCH mp.match m
            WHERE m.status = 'FINISHED'
              AND m.endedAt >= :since
            """)
    List<MatchParticipant> findFinishedSince(@Param("since") OffsetDateTime since);
}
