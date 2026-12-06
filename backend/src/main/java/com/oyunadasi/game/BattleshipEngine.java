package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class BattleshipEngine implements GameEngine {

    public static final int BOARD_SIZE = 6;
    private static final int TOTAL_CELLS = BOARD_SIZE * BOARD_SIZE;
    private static final int[] SHIP_LENGTHS = {3, 2, 2};
    private static final int HIT_SCORE = 25;
    private static final int WIN_BONUS = 140;

    @Override
    public String gameCode() {
        return "BATTLESHIP";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        if (room.getPlayers().size() != 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amiral Battı: Ada Filosu tam olarak 2 oyuncu gerektirir.");
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        Map<String, List<Integer>> ships = new LinkedHashMap<>();
        Map<String, Map<String, String>> shots = new LinkedHashMap<>();

        for (Long playerId : session.getPlayerOrder()) {
            String key = String.valueOf(playerId);
            ships.put(key, generateFleet());
            shots.put(key, new LinkedHashMap<>());
        }

        session.getStateData().put("boardSize", BOARD_SIZE);
        session.getStateData().put("ships", ships);
        session.getStateData().put("shots", shots);
        session.getStateData().put("lastShot", null);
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
        if (!"FIRE".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Amiral Battı hamlesi.");
        }
        if (userId == null || !userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ateş sırası sizde değil.");
        }

        int index = GameEngineSupport.asInt(payload != null ? payload.get("index") : null, -1);
        if (index < 0 || index >= TOTAL_CELLS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz hedef koordinatı.");
        }

        Long opponentId = findOpponent(session, userId);
        if (opponentId == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Rakip oyuncu bulunamadı.");
        }

        Map<String, List<Integer>> ships = readShips(session);
        Map<String, Map<String, String>> shots = readShots(session);

        String shooterKey = String.valueOf(userId);
        String opponentKey = String.valueOf(opponentId);
        String cellKey = String.valueOf(index);

        Map<String, String> myShots = shots.computeIfAbsent(shooterKey, k -> new LinkedHashMap<>());
        if (myShots.containsKey(cellKey)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu koordinata zaten ateş ettiniz.");
        }

        List<Integer> opponentShips = ships.getOrDefault(opponentKey, List.of());
        boolean hit = opponentShips.contains(index);
        myShots.put(cellKey, hit ? "HIT" : "MISS");
        session.getStateData().put("shots", shots);

        Map<String, Object> lastShot = new LinkedHashMap<>();
        lastShot.put("shooterId", userId);
        lastShot.put("index", index);
        lastShot.put("hit", hit);
        session.getStateData().put("lastShot", lastShot);

        if (hit) {
            GameEngineSupport.addScore(session, userId, HIT_SCORE);

            boolean allSunk = !opponentShips.isEmpty() && opponentShips.stream()
                    .allMatch(shipCell -> "HIT".equals(myShots.get(String.valueOf(shipCell))));

            if (allSunk) {
                GameEngineSupport.addScore(session, userId, WIN_BONUS);
                session.setPhase("FINISHED");
                session.setWinnerUserId(userId);
                session.setDraw(false);
                session.setTurnUserId(null);
            }
            // İsabetli atışta sıra aynı oyuncuda kalır.
        } else {
            session.setTurnUserId(opponentId);
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, List<Integer>> ships = readShips(session);
        Map<String, Map<String, String>> shots = readShots(session);

        boolean isParticipant = viewerUserId != null && session.getPlayerOrder().contains(viewerUserId);
        Long opponentId = isParticipant ? findOpponent(session, viewerUserId) : null;

        List<Integer> myShips = isParticipant
                ? new ArrayList<>(ships.getOrDefault(String.valueOf(viewerUserId), List.of()))
                : List.of();

        Map<String, String> enemyShots = isParticipant
                ? new LinkedHashMap<>(shots.getOrDefault(String.valueOf(viewerUserId), Map.of()))
                : Map.of();

        Map<String, String> incomingShots = (isParticipant && opponentId != null)
                ? new LinkedHashMap<>(shots.getOrDefault(String.valueOf(opponentId), Map.of()))
                : Map.of();

        Map<String, Integer> remainingShipCells = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            String playerKey = String.valueOf(playerId);
            Long attackerId = findOpponent(session, playerId);
            Map<String, String> attackerShots = attackerId != null
                    ? shots.getOrDefault(String.valueOf(attackerId), Map.of())
                    : Map.of();
            List<Integer> playerShips = ships.getOrDefault(playerKey, List.of());
            int remaining = 0;
            for (Integer cell : playerShips) {
                if (!"HIT".equals(attackerShots.get(String.valueOf(cell)))) {
                    remaining++;
                }
            }
            remainingShipCells.put(playerKey, remaining);
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("boardSize", BOARD_SIZE);
        view.put("myShips", myShips);
        view.put("enemyShots", enemyShots);
        view.put("incomingShots", incomingShots);
        view.put("remainingShipCells", remainingShipCells);
        view.put("lastShot", session.getStateData().get("lastShot"));
        view.put("allShips", "FINISHED".equals(session.getPhase()) ? copyShips(ships) : null);
        return view;
    }

    private List<Integer> generateFleet() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Set<Integer> occupied = new LinkedHashSet<>();

        for (int length : SHIP_LENGTHS) {
            boolean placed = false;
            for (int attempt = 0; attempt < 200; attempt++) {
                boolean horizontal = random.nextBoolean();
                int row = horizontal ? random.nextInt(BOARD_SIZE) : random.nextInt(BOARD_SIZE - length + 1);
                int col = horizontal ? random.nextInt(BOARD_SIZE - length + 1) : random.nextInt(BOARD_SIZE);

                List<Integer> candidate = new ArrayList<>(length);
                boolean overlaps = false;
                for (int i = 0; i < length; i++) {
                    int r = horizontal ? row : row + i;
                    int c = horizontal ? col + i : col;
                    int idx = r * BOARD_SIZE + c;
                    if (occupied.contains(idx)) {
                        overlaps = true;
                        break;
                    }
                    candidate.add(idx);
                }

                if (!overlaps) {
                    occupied.addAll(candidate);
                    placed = true;
                    break;
                }
            }

            if (!placed) {
                // Deterministik yedek yerleşim
                for (int r = 0; r < BOARD_SIZE && !placed; r++) {
                    for (int c = 0; c <= BOARD_SIZE - length && !placed; c++) {
                        List<Integer> candidate = new ArrayList<>(length);
                        boolean overlaps = false;
                        for (int i = 0; i < length; i++) {
                            int idx = r * BOARD_SIZE + (c + i);
                            if (occupied.contains(idx)) {
                                overlaps = true;
                                break;
                            }
                            candidate.add(idx);
                        }
                        if (!overlaps) {
                            occupied.addAll(candidate);
                            placed = true;
                        }
                    }
                }
            }
        }

        List<Integer> result = new ArrayList<>(occupied);
        Collections.sort(result);
        return result;
    }

    private Long findOpponent(GameSessionState session, Long userId) {
        return session.getPlayerOrder().stream()
                .filter(id -> !id.equals(userId))
                .findFirst()
                .orElse(null);
    }

    private Map<String, List<Integer>> readShips(GameSessionState session) {
        Map<String, List<Integer>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("ships");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(String.valueOf(entry.getKey()), GameEngineSupport.asIntList(entry.getValue()));
            }
        }
        return result;
    }

    private Map<String, Map<String, String>> readShots(GameSessionState session) {
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("shots");
        if (raw instanceof Map<?, ?> outer) {
            for (Map.Entry<?, ?> entry : outer.entrySet()) {
                Map<String, String> innerMap = new LinkedHashMap<>();
                if (entry.getValue() instanceof Map<?, ?> rawInner) {
                    for (Map.Entry<?, ?> cellEntry : rawInner.entrySet()) {
                        innerMap.put(String.valueOf(cellEntry.getKey()), GameEngineSupport.asString(cellEntry.getValue(), ""));
                    }
                }
                result.put(String.valueOf(entry.getKey()), innerMap);
            }
        }
        return result;
    }

    private Map<String, List<Integer>> copyShips(Map<String, List<Integer>> ships) {
        Map<String, List<Integer>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<Integer>> entry : ships.entrySet()) {
            copy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return copy;
    }
}
