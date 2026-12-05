package com.oyunadasi.dto;

import java.util.List;
import java.util.Map;

public final class GameDtos {

    private GameDtos() {}

    public record GameActionRequest(
            String actionType,
            Map<String, Object> payload
    ) {}

    public record GameSessionViewDto(
            String roomCode,
            String gameCode,
            Long matchId,
            String phase,
            int round,
            int maxRounds,
            Long turnUserId,
            Long winnerUserId,
            boolean draw,
            long roundStartedAtEpochMs,
            int roundDurationSeconds,
            List<Long> playerOrder,
            Map<Long, Integer> scores,
            Map<String, Object> state
    ) {}
}
