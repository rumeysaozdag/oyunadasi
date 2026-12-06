package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class RpsBlitzEngine implements GameEngine {

    private static final int MAX_ROUNDS = 5;
    private static final int ROUND_SECONDS = 20;
    private static final Set<String> VALID_MOVES = Set.of("ROCK", "PAPER", "SCISSORS");

    @Override
    public String gameCode() {
        return "RPS_BLITZ";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, MAX_ROUNDS, ROUND_SECONDS);
        session.setTurnUserId(null);
        session.getStateData().put("moves", new LinkedHashMap<String, Map<String, Object>>());
        session.getStateData().put("revealedMoves", null);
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
            throw new ApiException(HttpStatus.CONFLICT, "Blöf Taş-Kağıt-Makas oyunu sona erdi.");
        }

        if ("NEXT_ROUND".equalsIgnoreCase(actionType)) {
            if (!"ROUND_END".equals(session.getPhase())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Tüm oyuncular henüz hamlesini kilitlemedi.");
            }
            if (session.getRound() >= session.getMaxRounds()) {
                GameEngineSupport.finalizeByHighestScore(session);
                return session;
            }
            session.setRound(session.getRound() + 1);
            session.setPhase("ACTIVE");
            session.setRoundStartedAtEpochMs(System.currentTimeMillis());
            session.getStateData().put("moves", new LinkedHashMap<String, Map<String, Object>>());
            session.getStateData().put("revealedMoves", null);
            return session;
        }

        if (!"CHOOSE_MOVE".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Taş-Kağıt-Makas işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu tur için hamle seçimi kapandı.");
        }

        String move = GameEngineSupport.asString(payload != null ? payload.get("move") : null, "")
                .trim()
                .toUpperCase(Locale.ROOT);
        if (!VALID_MOVES.contains(move)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz hamle! Taş, Kağıt veya Makas seçmelisiniz.");
        }

        boolean doubleDown = asBoolean(payload != null ? payload.get("doubleDown") : null);

        Map<String, Map<String, Object>> moves = getMoves(session);
        String key = String.valueOf(userId);
        if (moves.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu turda hamlenizi zaten kilitlediniz.");
        }

        Map<String, Object> choice = new LinkedHashMap<>();
        choice.put("move", move);
        choice.put("doubleDown", doubleDown);
        moves.put(key, choice);
        session.getStateData().put("moves", moves);

        if (moves.size() >= session.getPlayerOrder().size()) {
            evaluateRound(session, moves);
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Map<String, Object>> moves = getMoves(session);
        Map<String, Object> myChoice = moves.get(String.valueOf(viewerUserId));

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("submittedUserIds", moves.keySet().stream().map(Long::valueOf).toList());
        view.put("myMove", myChoice != null ? myChoice.get("move") : null);
        view.put("myDoubleDown", myChoice != null && asBoolean(myChoice.get("doubleDown")));

        if ("ACTIVE".equals(session.getPhase())) {
            view.put("revealedMoves", null);
        } else {
            view.put("revealedMoves", session.getStateData().get("revealedMoves"));
        }
        return view;
    }

    private void evaluateRound(GameSessionState session, Map<String, Map<String, Object>> moves) {
        List<Long> players = session.getPlayerOrder();
        Map<String, Map<String, Object>> revealedMoves = new LinkedHashMap<>();

        for (Long playerId : players) {
            String key = String.valueOf(playerId);
            Map<String, Object> choice = moves.get(key);
            if (choice == null) {
                continue;
            }
            String myMove = GameEngineSupport.asString(choice.get("move"), "ROCK");
            boolean doubleDown = asBoolean(choice.get("doubleDown"));

            int wins = 0;
            int losses = 0;
            for (Long opponentId : players) {
                if (opponentId.equals(playerId)) {
                    continue;
                }
                Map<String, Object> oppChoice = moves.get(String.valueOf(opponentId));
                if (oppChoice == null) {
                    continue;
                }
                String oppMove = GameEngineSupport.asString(oppChoice.get("move"), "ROCK");
                if (beats(myMove, oppMove)) {
                    wins++;
                } else if (beats(oppMove, myMove)) {
                    losses++;
                }
            }

            int delta;
            if (doubleDown) {
                delta = wins > 0 ? wins * 80 : -20;
            } else {
                delta = wins * 40 - losses * 10;
            }

            int currentScore = session.getScores().getOrDefault(playerId, 0);
            session.getScores().put(playerId, Math.max(0, currentScore + delta));

            Map<String, Object> revealed = new LinkedHashMap<>();
            revealed.put("move", myMove);
            revealed.put("doubleDown", doubleDown);
            revealed.put("delta", delta);
            revealedMoves.put(key, revealed);
        }

        session.getStateData().put("revealedMoves", revealedMoves);
        session.setPhase("ROUND_END");

        if (session.getRound() >= session.getMaxRounds()) {
            GameEngineSupport.finalizeByHighestScore(session);
        }
    }

    private boolean beats(String first, String second) {
        return ("ROCK".equals(first) && "SCISSORS".equals(second))
                || ("PAPER".equals(first) && "ROCK".equals(second))
                || ("SCISSORS".equals(first) && "PAPER".equals(second));
    }

    private Map<String, Map<String, Object>> getMoves(GameSessionState session) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("moves");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() instanceof Map<?, ?> inner) {
                    Map<String, Object> clean = new LinkedHashMap<>();
                    clean.put("move", GameEngineSupport.asString(inner.get("move"), ""));
                    clean.put("doubleDown", asBoolean(inner.get("doubleDown")));
                    result.put(String.valueOf(entry.getKey()), clean);
                }
            }
        }
        return result;
    }

    private boolean asBoolean(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            return Boolean.parseBoolean(s.trim());
        }
        return false;
    }
}
