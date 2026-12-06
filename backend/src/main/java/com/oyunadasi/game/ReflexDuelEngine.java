package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class ReflexDuelEngine implements GameEngine {

    private static final int MAX_ROUNDS = 5;
    private static final int ROUND_TIMEOUT_SECONDS = 10;
    private static final int MIN_DELAY_MS = 2000;
    private static final int MAX_DELAY_MS = 4000;
    private static final int FOUL_PENALTY = 20;

    @Override
    public String gameCode() {
        return "REFLEX_DUEL";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, MAX_ROUNDS, ROUND_TIMEOUT_SECONDS);
        session.setTurnUserId(null); // Herkes eş zamanlı tepki verir
        setupRound(session, 1);
        return session;
    }

    @Override
    public GameSessionState handleAction(
            GameSessionState session,
            Long userId,
            String actionType,
            Map<String, Object> payload
    ) {
        if ("FINISHED".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Refleks Savaşı sona erdi.");
        }

        if (!session.getPlayerOrder().contains(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu odadaki aktif oyunculardan değilsiniz.");
        }

        String action = actionType != null ? actionType.trim().toUpperCase(Locale.ROOT) : "";

        if ("NEXT_ROUND".equals(action)) {
            if ("ROUND_END".equals(session.getPhase()) || isRoundExpired(session)) {
                return advanceRound(session);
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mevcut tur henüz tamamlanmadı.");
        }

        if (!"TAP".equals(action)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz refleks oyunu işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu tur için tepki süresi kapandı.");
        }

        Map<String, Map<String, Object>> taps = getTapsMap(session);
        String key = String.valueOf(userId);
        if (taps.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu turda zaten bastınız.");
        }

        long now = System.currentTimeMillis();
        long goAtEpochMs = asLong(session.getStateData().get("goAtEpochMs"), now);

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("userId", userId);

        if (now < goAtEpochMs) {
            // Erken basma cezası (taban 0)
            record.put("reactionMs", -1L);
            record.put("foul", true);
            record.put("points", -FOUL_PENALTY);
            record.put("rank", null);

            int currentScore = session.getScores().getOrDefault(userId, 0);
            session.getScores().put(userId, Math.max(0, currentScore - FOUL_PENALTY));
        } else {
            long reactionMs = Math.max(0L, now - goAtEpochMs);
            int existingValid = 0;
            for (Map<String, Object> entry : taps.values()) {
                if (!Boolean.TRUE.equals(entry.get("foul"))) {
                    existingValid++;
                }
            }
            int rank = existingValid + 1;
            int points = switch (rank) {
                case 1 -> 100;
                case 2 -> 60;
                default -> 30;
            };

            record.put("reactionMs", reactionMs);
            record.put("foul", false);
            record.put("points", points);
            record.put("rank", rank);

            GameEngineSupport.addScore(session, userId, points);
            if (rank == 1) {
                session.getStateData().put("roundWinnerUserId", userId);
            }
        }

        taps.put(key, record);
        session.getStateData().put("taps", taps);

        if (taps.size() >= session.getPlayerOrder().size()) {
            if (session.getRound() >= session.getMaxRounds()) {
                GameEngineSupport.finalizeByHighestScore(session);
            } else {
                session.setPhase("ROUND_END");
            }
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Map<String, Object>> taps = getTapsMap(session);
        long now = System.currentTimeMillis();

        List<Long> tappedUserIds = new ArrayList<>();
        for (String key : taps.keySet()) {
            Long parsed = asLong(key, null);
            if (parsed != null) {
                tappedUserIds.add(parsed);
            }
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("goAtEpochMs", asLong(session.getStateData().get("goAtEpochMs"), now));
        view.put("serverNowEpochMs", now);
        view.put("taps", taps);
        view.put("tappedUserIds", tappedUserIds);
        view.put("roundWinnerUserId", asLong(session.getStateData().get("roundWinnerUserId"), null));
        view.put("myTap", viewerUserId != null ? taps.get(String.valueOf(viewerUserId)) : null);
        return view;
    }

    private GameSessionState advanceRound(GameSessionState session) {
        if (session.getRound() >= session.getMaxRounds()) {
            GameEngineSupport.finalizeByHighestScore(session);
            return session;
        }
        setupRound(session, session.getRound() + 1);
        return session;
    }

    private void setupRound(GameSessionState session, int round) {
        long now = System.currentTimeMillis();
        long delayMs = MIN_DELAY_MS + ThreadLocalRandom.current().nextInt(MAX_DELAY_MS - MIN_DELAY_MS + 1);
        session.setRound(round);
        session.setPhase("ACTIVE");
        session.setTurnUserId(null);
        session.setRoundStartedAtEpochMs(now);
        session.getStateData().put("goAtEpochMs", now + delayMs);
        session.getStateData().put("taps", new LinkedHashMap<String, Map<String, Object>>());
        session.getStateData().put("roundWinnerUserId", null);
    }

    private boolean isRoundExpired(GameSessionState session) {
        long elapsed = System.currentTimeMillis() - session.getRoundStartedAtEpochMs();
        return elapsed >= ROUND_TIMEOUT_SECONDS * 1000L;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Map<String, Object>> getTapsMap(GameSessionState session) {
        Object raw = session.getStateData().get("taps");
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() instanceof Map<?, ?> valMap) {
                    Map<String, Object> copy = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> inner : valMap.entrySet()) {
                        if (inner.getKey() != null) {
                            copy.put(String.valueOf(inner.getKey()), inner.getValue());
                        }
                    }
                    result.put(String.valueOf(entry.getKey()), copy);
                }
            }
        }
        return result;
    }

    private Long asLong(Object value, Long fallback) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        if (value instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }
}
