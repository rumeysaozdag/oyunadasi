package com.oyunadasi.game;

import com.oyunadasi.room.RoomPlayerState;
import com.oyunadasi.room.RoomState;

import java.util.*;

public final class GameEngineSupport {

    private GameEngineSupport() {}

    public static GameSessionState baseSession(RoomState room, Long matchId, int maxRounds, int roundDurationSeconds) {
        GameSessionState session = new GameSessionState();
        session.setRoomCode(room.getRoomCode());
        session.setGameCode(room.getGameCode());
        session.setMatchId(matchId);
        session.setPhase("ACTIVE");
        session.setRound(1);
        session.setMaxRounds(maxRounds);
        session.setRoundStartedAtEpochMs(System.currentTimeMillis());
        session.setRoundDurationSeconds(roundDurationSeconds);

        List<Long> order = new ArrayList<>();
        Map<Long, Integer> scores = new LinkedHashMap<>();
        for (RoomPlayerState p : room.getPlayers()) {
            order.add(p.getUserId());
            scores.put(p.getUserId(), 0);
        }
        session.setPlayerOrder(order);
        session.setScores(scores);
        session.setTurnUserId(order.isEmpty() ? null : order.get(0));
        return session;
    }

    public static void addScore(GameSessionState session, Long userId, int delta) {
        session.getScores().merge(userId, delta, Integer::sum);
    }

    public static void finalizeByHighestScore(GameSessionState session) {
        session.setPhase("FINISHED");
        session.setTurnUserId(null);

        int maxScore = Integer.MIN_VALUE;
        List<Long> topPlayers = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : session.getScores().entrySet()) {
            int val = entry.getValue() != null ? entry.getValue() : 0;
            if (val > maxScore) {
                maxScore = val;
                topPlayers.clear();
                topPlayers.add(entry.getKey());
            } else if (val == maxScore) {
                topPlayers.add(entry.getKey());
            }
        }

        if (topPlayers.size() == 1) {
            session.setWinnerUserId(topPlayers.get(0));
            session.setDraw(false);
        } else {
            session.setWinnerUserId(null);
            session.setDraw(true);
        }
    }

    public static int asInt(Object value, int fallback) {
        if (value instanceof Number num) {
            return num.intValue();
        }
        if (value instanceof String str) {
            try {
                return Integer.parseInt(str.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public static double asDouble(Object value, double fallback) {
        if (value instanceof Number num) {
            return num.doubleValue();
        }
        return fallback;
    }

    public static String asString(Object value, String fallback) {
        return value != null ? String.valueOf(value) : fallback;
    }

    @SuppressWarnings("unchecked")
    public static List<String> asStringList(Object value) {
        if (value instanceof List<?> raw) {
            List<String> list = new ArrayList<>(raw.size());
            for (Object item : raw) {
                list.add(item != null ? String.valueOf(item) : "");
            }
            return list;
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public static List<Integer> asIntList(Object value) {
        if (value instanceof List<?> raw) {
            List<Integer> list = new ArrayList<>(raw.size());
            for (Object item : raw) {
                list.add(asInt(item, 0));
            }
            return list;
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public static List<Boolean> asBoolList(Object value) {
        if (value instanceof List<?> raw) {
            List<Boolean> list = new ArrayList<>(raw.size());
            for (Object item : raw) {
                list.add(Boolean.TRUE.equals(item));
            }
            return list;
        }
        return new ArrayList<>();
    }
}
