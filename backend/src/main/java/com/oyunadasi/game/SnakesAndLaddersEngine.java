package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class SnakesAndLaddersEngine implements GameEngine {

    public static final int BOARD_SIZE = 50;
    private static final int LADDER_BONUS = 15;
    private static final int WIN_BONUS = 130;

    private static final Map<Integer, Integer> LADDERS = Map.of(
            4, 16,
            11, 26,
            20, 34,
            29, 42
    );

    private static final Map<Integer, Integer> SNAKES = Map.of(
            18, 7,
            31, 19,
            40, 24,
            47, 33
    );

    @Override
    public String gameCode() {
        return "SNAKES_LADDERS";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        int count = room.getPlayers().size();
        if (count < 2 || count > 4) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Yılanlar ve Merdivenler 2 ile 4 oyuncu arasında oynanır.");
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        Map<String, Integer> positions = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            positions.put(String.valueOf(playerId), 0);
        }

        Map<String, Integer> laddersPublic = new LinkedHashMap<>();
        LADDERS.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> laddersPublic.put(String.valueOf(e.getKey()), e.getValue()));

        Map<String, Integer> snakesPublic = new LinkedHashMap<>();
        SNAKES.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> snakesPublic.put(String.valueOf(e.getKey()), e.getValue()));

        session.getStateData().put("positions", positions);
        session.getStateData().put("boardSize", BOARD_SIZE);
        session.getStateData().put("ladders", laddersPublic);
        session.getStateData().put("snakes", snakesPublic);
        session.getStateData().put("lastRoll", null);
        session.getStateData().put("lastMoverUserId", null);
        session.getStateData().put("lastEvent", "Adanın 50 karelik parkuru hazır! İlk oyuncu zar atsın.");
        session.getStateData().put("lastEventType", "START");
        return session;
    }

    @Override
    public GameSessionState handleAction(
            GameSessionState session,
            Long userId,
            String actionType,
            Map<String, Object> payload
    ) {
        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Oyun zaten sona erdi.");
        }
        if (!"ROLL_DICE".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Yılanlar ve Merdivenler hamlesi.");
        }
        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Zar atma sırası sizde değil.");
        }

        Map<String, Integer> positions = readPositions(session);
        String userKey = String.valueOf(userId);
        int currentPos = positions.getOrDefault(userKey, 0);

        int roll = ThreadLocalRandom.current().nextInt(1, 7);
        int landed = Math.min(BOARD_SIZE, currentPos + roll);
        int finalPos = landed;
        String eventType;
        String eventText;

        if (LADDERS.containsKey(landed)) {
            finalPos = LADDERS.get(landed);
            GameEngineSupport.addScore(session, userId, LADDER_BONUS);
            eventType = "LADDER";
            eventText = "Zar " + roll + " geldi! " + landed + ". karedeki merdivenle " + finalPos + ". kareye tırmandı (+15 puan)!";
        } else if (SNAKES.containsKey(landed)) {
            finalPos = SNAKES.get(landed);
            eventType = "SNAKE";
            eventText = "Zar " + roll + " geldi! " + landed + ". karedeki yılan onu " + finalPos + ". kareye kaydırdı!";
        } else {
            eventType = "NORMAL";
            eventText = "Zar " + roll + " geldi! " + finalPos + ". kareye ilerledi.";
        }

        positions.put(userKey, finalPos);
        session.getStateData().put("positions", positions);
        session.getStateData().put("lastRoll", roll);
        session.getStateData().put("lastMoverUserId", userId);

        if (finalPos == BOARD_SIZE) {
            GameEngineSupport.addScore(session, userId, WIN_BONUS);
            session.getStateData().put("lastEventType", "WIN");
            session.getStateData().put("lastEvent", "Zar " + roll + " geldi ve 50. kareye ulaşıp oyunu kazandı (+130 puan)!");
            session.setPhase("FINISHED");
            session.setWinnerUserId(userId);
            session.setDraw(false);
            session.setTurnUserId(null);
            return session;
        }

        session.getStateData().put("lastEventType", eventType);
        session.getStateData().put("lastEvent", eventText);

        List<Long> order = session.getPlayerOrder();
        int idx = Math.max(0, order.indexOf(userId));
        session.setTurnUserId(order.get((idx + 1) % order.size()));
        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("positions", session.getStateData().get("positions"));
        view.put("boardSize", session.getStateData().getOrDefault("boardSize", BOARD_SIZE));
        view.put("ladders", session.getStateData().get("ladders"));
        view.put("snakes", session.getStateData().get("snakes"));
        view.put("lastRoll", session.getStateData().get("lastRoll"));
        view.put("lastMoverUserId", session.getStateData().get("lastMoverUserId"));
        view.put("lastEvent", session.getStateData().getOrDefault("lastEvent", ""));
        view.put("lastEventType", session.getStateData().getOrDefault("lastEventType", "START"));
        return view;
    }

    private Map<String, Integer> readPositions(GameSessionState session) {
        Map<String, Integer> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("positions");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(String.valueOf(entry.getKey()), GameEngineSupport.asInt(entry.getValue(), 0));
            }
        }
        for (Long pid : session.getPlayerOrder()) {
            result.putIfAbsent(String.valueOf(pid), 0);
        }
        return result;
    }
}
