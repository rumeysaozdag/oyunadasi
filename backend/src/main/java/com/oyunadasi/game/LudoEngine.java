package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class LudoEngine implements GameEngine {

    public static final int TRACK_LENGTH = 28;
    public static final int FINISH_POS = 28;
    public static final int HOME_POS = -1;
    public static final int TOKENS_PER_PLAYER = 2;
    private static final int SEGMENT_OFFSET = 7;
    private static final int CAPTURE_BONUS = 30;
    private static final int TOKEN_FINISH_BONUS = 50;
    private static final int WIN_BONUS = 150;
    private static final int MAX_LOG_SIZE = 6;

    @Override
    public String gameCode() {
        return "LUDO";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        int count = room.getPlayers().size();
        if (count < 2 || count > 4) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kızma Birader 2 ile 4 oyuncu arasında oynanır.");
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        Map<String, List<Integer>> tokens = new LinkedHashMap<>();
        Map<String, Integer> playerIndices = new LinkedHashMap<>();
        List<Long> order = session.getPlayerOrder();
        for (int i = 0; i < order.size(); i++) {
            String key = String.valueOf(order.get(i));
            tokens.put(key, new ArrayList<>(List.of(HOME_POS, HOME_POS)));
            playerIndices.put(key, i);
        }

        List<String> eventLog = new ArrayList<>();
        eventLog.add("Kızma Birader başladı! Üsten çıkmak için 6 at.");

        session.getStateData().put("tokens", tokens);
        session.getStateData().put("playerIndices", playerIndices);
        session.getStateData().put("trackLength", TRACK_LENGTH);
        session.getStateData().put("pendingDice", null);
        session.getStateData().put("lastRoll", null);
        session.getStateData().put("movableTokens", new ArrayList<Integer>());
        session.getStateData().put("lastMessage", "Oyun başladı! İlk oyuncu zar atabilir.");
        session.getStateData().put("eventLog", eventLog);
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
        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Hamle sırası sizde değil.");
        }

        String action = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "";
        return switch (action) {
            case "ROLL_DICE" -> handleRollDice(session, userId);
            case "MOVE_TOKEN" -> handleMoveToken(session, userId, payload);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Kızma Birader hamlesi.");
        };
    }

    private GameSessionState handleRollDice(GameSessionState session, Long userId) {
        Integer pendingDice = readNullableInt(session.getStateData().get("pendingDice"));
        if (pendingDice != null) {
            throw new ApiException(HttpStatus.CONFLICT, "Önce zar attığınız taşınızı hareket ettirmelisiniz.");
        }

        int roll = ThreadLocalRandom.current().nextInt(1, 7);
        Map<String, List<Integer>> tokens = readTokensMap(session);
        List<Integer> myTokens = tokens.getOrDefault(String.valueOf(userId), new ArrayList<>(List.of(HOME_POS, HOME_POS)));
        List<Integer> movable = computeMovableTokens(myTokens, roll);

        session.getStateData().put("lastRoll", roll);

        if (movable.isEmpty()) {
            session.getStateData().put("pendingDice", null);
            session.getStateData().put("movableTokens", new ArrayList<Integer>());
            String msg = "Zar " + roll + " geldi. Oynanabilecek taş yok, sıra sonraki oyuncuya geçti.";
            recordMessage(session, msg);
            advanceTurn(session, userId);
            return session;
        }

        session.getStateData().put("pendingDice", roll);
        session.getStateData().put("movableTokens", movable);
        String msg = "Zar " + roll + " geldi! Hareket ettirmek istediğin taşı seç.";
        recordMessage(session, msg);
        return session;
    }

    private GameSessionState handleMoveToken(GameSessionState session, Long userId, Map<String, Object> payload) {
        Integer pendingDice = readNullableInt(session.getStateData().get("pendingDice"));
        if (pendingDice == null) {
            throw new ApiException(HttpStatus.CONFLICT, "Hamle yapmadan önce zar atmalısınız.");
        }

        int tokenIndex = GameEngineSupport.asInt(payload != null ? payload.get("tokenIndex") : null, -1);
        if (tokenIndex < 0 || tokenIndex >= TOKENS_PER_PLAYER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz taş seçimi.");
        }

        Map<String, List<Integer>> tokens = readTokensMap(session);
        String userKey = String.valueOf(userId);
        List<Integer> myTokens = tokens.computeIfAbsent(userKey, k -> new ArrayList<>(List.of(HOME_POS, HOME_POS)));
        List<Integer> movable = computeMovableTokens(myTokens, pendingDice);
        if (!movable.contains(tokenIndex)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Seçilen taş bu zar ile hareket edemez.");
        }

        int oldPos = myTokens.get(tokenIndex);
        int newPos = (oldPos == HOME_POS) ? 0 : (oldPos + pendingDice);
        myTokens.set(tokenIndex, newPos);

        int myPlayerIdx = resolvePlayerIndex(session, userId);
        int capturedCount = 0;

        if (newPos >= 0 && newPos < TRACK_LENGTH) {
            int myGlobal = toGlobalTile(myPlayerIdx, newPos);
            for (Long otherId : session.getPlayerOrder()) {
                if (otherId.equals(userId)) {
                    continue;
                }
                int otherPlayerIdx = resolvePlayerIndex(session, otherId);
                List<Integer> otherTokens = tokens.get(String.valueOf(otherId));
                if (otherTokens == null) {
                    continue;
                }
                for (int j = 0; j < otherTokens.size(); j++) {
                    int otherPos = otherTokens.get(j);
                    if (otherPos >= 0 && otherPos < TRACK_LENGTH && toGlobalTile(otherPlayerIdx, otherPos) == myGlobal) {
                        otherTokens.set(j, HOME_POS);
                        GameEngineSupport.addScore(session, userId, CAPTURE_BONUS);
                        capturedCount++;
                    }
                }
            }
        }

        boolean tokenFinished = (newPos == FINISH_POS);
        if (tokenFinished) {
            GameEngineSupport.addScore(session, userId, TOKEN_FINISH_BONUS);
        }

        session.getStateData().put("tokens", tokens);
        session.getStateData().put("pendingDice", null);
        session.getStateData().put("movableTokens", new ArrayList<Integer>());

        boolean allFinished = myTokens.stream().allMatch(pos -> pos == FINISH_POS);
        if (allFinished) {
            GameEngineSupport.addScore(session, userId, WIN_BONUS);
            session.setPhase("FINISHED");
            session.setWinnerUserId(userId);
            session.setDraw(false);
            session.setTurnUserId(null);
            recordMessage(session, "İki taş da hedefe ulaştı! Kızma Birader kazanıldı (+150 puan)!");
            return session;
        }

        StringBuilder msg = new StringBuilder();
        if (oldPos == HOME_POS) {
            msg.append("Taş ").append(tokenIndex + 1).append(" üsten çıkıp başlangıç karesine girdi.");
        } else if (tokenFinished) {
            msg.append("Taş ").append(tokenIndex + 1).append(" hedefe ulaştı (+50 puan)!");
        } else {
            msg.append("Taş ").append(tokenIndex + 1).append(" ").append(newPos).append(". adıma ilerledi.");
        }

        if (capturedCount > 0) {
            msg.append(" Rakip taş kırıldı (+").append(capturedCount * CAPTURE_BONUS).append(" puan)!");
        }

        if (pendingDice == 6) {
            msg.append(" 6 geldiği için ekstra tur!");
            recordMessage(session, msg.toString());
            // Keep turnUserId on current player for extra turn
        } else {
            recordMessage(session, msg.toString());
            advanceTurn(session, userId);
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("tokens", session.getStateData().get("tokens"));
        view.put("playerIndices", session.getStateData().get("playerIndices"));
        view.put("trackLength", session.getStateData().getOrDefault("trackLength", TRACK_LENGTH));
        view.put("pendingDice", session.getStateData().get("pendingDice"));
        view.put("lastRoll", session.getStateData().get("lastRoll"));
        view.put("movableTokens", session.getStateData().getOrDefault("movableTokens", List.of()));
        view.put("lastMessage", session.getStateData().getOrDefault("lastMessage", ""));
        view.put("eventLog", session.getStateData().getOrDefault("eventLog", List.of()));
        return view;
    }

    private List<Integer> computeMovableTokens(List<Integer> playerTokens, int roll) {
        List<Integer> movable = new ArrayList<>();
        for (int i = 0; i < playerTokens.size(); i++) {
            int pos = playerTokens.get(i);
            if (pos == HOME_POS && roll == 6) {
                movable.add(i);
            } else if (pos >= 0 && pos < TRACK_LENGTH && pos + roll <= FINISH_POS) {
                movable.add(i);
            }
        }
        return movable;
    }

    private int toGlobalTile(int playerIdx, int localPos) {
        return (playerIdx * SEGMENT_OFFSET + localPos) % TRACK_LENGTH;
    }

    private int resolvePlayerIndex(GameSessionState session, Long userId) {
        Object raw = session.getStateData().get("playerIndices");
        if (raw instanceof Map<?, ?> map) {
            int idx = GameEngineSupport.asInt(map.get(String.valueOf(userId)), -1);
            if (idx >= 0) {
                return idx;
            }
        }
        int idx = session.getPlayerOrder().indexOf(userId);
        return Math.max(0, idx);
    }

    private void advanceTurn(GameSessionState session, Long currentUserId) {
        List<Long> order = session.getPlayerOrder();
        if (order.isEmpty()) {
            return;
        }
        int idx = order.indexOf(currentUserId);
        int nextIdx = (idx + 1) % order.size();
        session.setTurnUserId(order.get(nextIdx));
    }

    private void recordMessage(GameSessionState session, String message) {
        session.getStateData().put("lastMessage", message);
        List<String> log = GameEngineSupport.asStringList(session.getStateData().get("eventLog"));
        log.add(0, message);
        if (log.size() > MAX_LOG_SIZE) {
            log = new ArrayList<>(log.subList(0, MAX_LOG_SIZE));
        }
        session.getStateData().put("eventLog", log);
    }

    private Map<String, List<Integer>> readTokensMap(GameSessionState session) {
        Map<String, List<Integer>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("tokens");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                List<Integer> list = GameEngineSupport.asIntList(entry.getValue());
                while (list.size() < TOKENS_PER_PLAYER) {
                    list.add(HOME_POS);
                }
                result.put(key, list);
            }
        }
        for (Long pid : session.getPlayerOrder()) {
            result.computeIfAbsent(String.valueOf(pid), k -> new ArrayList<>(List.of(HOME_POS, HOME_POS)));
        }
        return result;
    }

    private Integer readNullableInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number num) {
            return num.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            try {
                return Integer.parseInt(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
