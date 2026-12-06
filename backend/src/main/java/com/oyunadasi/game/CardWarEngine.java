package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class CardWarEngine implements GameEngine {

    private static final List<String> COLORS = List.of("LILA", "PEMBE", "SARI", "MINT");
    private static final List<String> NUMERIC_VALUES = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9");
    private static final List<String> SPECIAL_VALUES = List.of("PAS", "+2");
    private static final int INITIAL_HAND_SIZE = 5;
    private static final int PLAY_SCORE = 15;
    private static final int WIN_SCORE = 140;

    @Override
    public String gameCode() {
        return "CARD_WAR";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        int count = room.getPlayers().size();
        if (count < 2 || count > 4) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kart Savaşı 2 ile 4 oyuncu arasında oynanır.");
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);

        List<Map<String, String>> deck = buildShuffledDeck();
        Map<String, List<Map<String, String>>> hands = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            List<Map<String, String>> hand = new ArrayList<>();
            for (int i = 0; i < INITIAL_HAND_SIZE && !deck.isEmpty(); i++) {
                hand.add(deck.remove(deck.size() - 1));
            }
            hands.put(String.valueOf(playerId), hand);
        }

        // Flip 1 starting discard card (numeric)
        Map<String, String> topCard = null;
        for (int i = deck.size() - 1; i >= 0; i--) {
            if (isNumericValue(deck.get(i).get("value"))) {
                topCard = deck.remove(i);
                break;
            }
        }
        if (topCard == null) {
            topCard = createCard("LILA", "1");
        }

        List<Map<String, String>> discardPile = new ArrayList<>();
        discardPile.add(topCard);

        session.getStateData().put("hands", hands);
        session.getStateData().put("deck", deck);
        session.getStateData().put("discardPile", discardPile);
        session.getStateData().put("topCard", topCard);
        session.getStateData().put(
                "lastActionText",
                "Oyun başladı! Ortadaki kart: " + colorDisplayName(topCard.get("color")) + " " + topCard.get("value") + "."
        );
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
            case "PLAY_CARD" -> handlePlayCard(session, userId, payload);
            case "DRAW_CARD" -> handleDrawCard(session, userId);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Kart Savaşı hamlesi.");
        };
    }

    private GameSessionState handlePlayCard(GameSessionState session, Long userId, Map<String, Object> payload) {
        int cardIndex = GameEngineSupport.asInt(payload != null ? payload.get("cardIndex") : null, -1);

        Map<String, List<Map<String, String>>> hands = readHands(session);
        List<Map<String, String>> deck = readCardList(session.getStateData().get("deck"));
        List<Map<String, String>> discardPile = readCardList(session.getStateData().get("discardPile"));
        Map<String, String> topCard = readCard(session.getStateData().get("topCard"));

        List<Map<String, String>> myHand = hands.computeIfAbsent(String.valueOf(userId), k -> new ArrayList<>());
        if (cardIndex < 0 || cardIndex >= myHand.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz kart seçimi.");
        }

        Map<String, String> chosen = myHand.get(cardIndex);
        if (topCard != null && !matchesCard(chosen, topCard)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Bu kart oynanamaz. Ortadaki kartla aynı renk veya aynı değer olmalı."
            );
        }

        myHand.remove(cardIndex);
        discardPile.add(chosen);
        GameEngineSupport.addScore(session, userId, PLAY_SCORE);

        session.getStateData().put("topCard", chosen);

        if (myHand.isEmpty()) {
            GameEngineSupport.addScore(session, userId, WIN_SCORE);
            session.getStateData().put("hands", hands);
            session.getStateData().put("deck", deck);
            session.getStateData().put("discardPile", discardPile);
            session.getStateData().put(
                    "lastActionText",
                    "Elindeki son kartı (" + colorDisplayName(chosen.get("color")) + " " + chosen.get("value") + ") oynadı ve kazandı (+140 puan)!"
            );
            session.setPhase("FINISHED");
            session.setWinnerUserId(userId);
            session.setDraw(false);
            session.setTurnUserId(null);
            return session;
        }

        List<Long> order = session.getPlayerOrder();
        int currentIdx = Math.max(0, order.indexOf(userId));
        int playerCount = order.size();
        String value = chosen.get("value");
        String colorLabel = colorDisplayName(chosen.get("color"));

        if ("PAS".equals(value)) {
            int nextAfterSkipIdx = (currentIdx + 2) % playerCount;
            session.setTurnUserId(order.get(nextAfterSkipIdx));
            session.getStateData().put(
                    "lastActionText",
                    colorLabel + " PAS oynandı! Sıradaki oyuncu pas geçti (+15 puan)."
            );
        } else if ("+2".equals(value)) {
            Long victimId = order.get((currentIdx + 1) % playerCount);
            List<Map<String, String>> victimHand = hands.computeIfAbsent(String.valueOf(victimId), k -> new ArrayList<>());
            int drawn = 0;
            for (int i = 0; i < 2; i++) {
                Map<String, String> card = drawOneCard(deck, discardPile);
                if (card != null) {
                    victimHand.add(card);
                    drawn++;
                }
            }
            int nextAfterSkipIdx = (currentIdx + 2) % playerCount;
            session.setTurnUserId(order.get(nextAfterSkipIdx));
            session.getStateData().put(
                    "lastActionText",
                    colorLabel + " +2 oynandı! Sıradaki oyuncu " + drawn + " kart çekti ve sırasını kaybetti (+15 puan)."
            );
        } else {
            int nextIdx = (currentIdx + 1) % playerCount;
            session.setTurnUserId(order.get(nextIdx));
            session.getStateData().put(
                    "lastActionText",
                    colorLabel + " " + value + " oynandı (+15 puan)."
            );
        }

        session.getStateData().put("hands", hands);
        session.getStateData().put("deck", deck);
        session.getStateData().put("discardPile", discardPile);
        return session;
    }

    private GameSessionState handleDrawCard(GameSessionState session, Long userId) {
        Map<String, List<Map<String, String>>> hands = readHands(session);
        List<Map<String, String>> deck = readCardList(session.getStateData().get("deck"));
        List<Map<String, String>> discardPile = readCardList(session.getStateData().get("discardPile"));

        List<Map<String, String>> myHand = hands.computeIfAbsent(String.valueOf(userId), k -> new ArrayList<>());
        Map<String, String> drawnCard = drawOneCard(deck, discardPile);
        if (drawnCard != null) {
            myHand.add(drawnCard);
            session.getStateData().put("lastActionText", "Desteden 1 kart çekildi, sıra sonraki oyuncuya geçti.");
        } else {
            session.getStateData().put("lastActionText", "Destede kart kalmadı, sıra sonraki oyuncuya geçti.");
        }

        List<Long> order = session.getPlayerOrder();
        int currentIdx = Math.max(0, order.indexOf(userId));
        session.setTurnUserId(order.get((currentIdx + 1) % order.size()));

        session.getStateData().put("hands", hands);
        session.getStateData().put("deck", deck);
        session.getStateData().put("discardPile", discardPile);
        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, List<Map<String, String>>> hands = readHands(session);
        List<Map<String, String>> deck = readCardList(session.getStateData().get("deck"));

        Map<String, Integer> handCounts = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            String key = String.valueOf(playerId);
            handCounts.put(key, hands.getOrDefault(key, List.of()).size());
        }

        List<Map<String, String>> myHand = List.of();
        if (viewerUserId != null) {
            List<Map<String, String>> viewerCards = hands.get(String.valueOf(viewerUserId));
            if (viewerCards != null) {
                myHand = new ArrayList<>(viewerCards);
            }
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("myHand", myHand);
        view.put("handCounts", handCounts);
        view.put("topCard", session.getStateData().get("topCard"));
        view.put("lastActionText", session.getStateData().getOrDefault("lastActionText", ""));
        view.put("deckCount", deck.size());
        return view;
    }

    private List<Map<String, String>> buildShuffledDeck() {
        List<Map<String, String>> deck = new ArrayList<>();
        for (String color : COLORS) {
            for (int copy = 0; copy < 2; copy++) {
                for (String val : NUMERIC_VALUES) {
                    deck.add(createCard(color, val));
                }
                for (String special : SPECIAL_VALUES) {
                    deck.add(createCard(color, special));
                }
            }
        }
        Collections.shuffle(deck);
        return deck;
    }

    private Map<String, String> createCard(String color, String value) {
        Map<String, String> card = new LinkedHashMap<>();
        card.put("color", color);
        card.put("value", value);
        return card;
    }

    private boolean isNumericValue(String value) {
        return value != null && NUMERIC_VALUES.contains(value);
    }

    private boolean matchesCard(Map<String, String> candidate, Map<String, String> topCard) {
        String cColor = candidate.get("color");
        String cValue = candidate.get("value");
        return Objects.equals(cColor, topCard.get("color")) || Objects.equals(cValue, topCard.get("value"));
    }

    private Map<String, String> drawOneCard(
            List<Map<String, String>> deck,
            List<Map<String, String>> discardPile
    ) {
        if (deck.isEmpty() && discardPile.size() > 1) {
            Map<String, String> currentTop = discardPile.remove(discardPile.size() - 1);
            deck.addAll(discardPile);
            discardPile.clear();
            discardPile.add(currentTop);
            Collections.shuffle(deck);
        }
        if (deck.isEmpty()) {
            return null;
        }
        return deck.remove(deck.size() - 1);
    }

    private String colorDisplayName(String color) {
        if (color == null) {
            return "";
        }
        return switch (color) {
            case "LILA" -> "Lila";
            case "PEMBE" -> "Pembe";
            case "SARI" -> "Sarı";
            case "MINT" -> "Mint";
            default -> color;
        };
    }

    private Map<String, List<Map<String, String>>> readHands(GameSessionState session) {
        Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("hands");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(String.valueOf(entry.getKey()), readCardList(entry.getValue()));
            }
        }
        for (Long pid : session.getPlayerOrder()) {
            result.computeIfAbsent(String.valueOf(pid), k -> new ArrayList<>());
        }
        return result;
    }

    private List<Map<String, String>> readCardList(Object raw) {
        List<Map<String, String>> list = new ArrayList<>();
        if (raw instanceof List<?> items) {
            for (Object item : items) {
                Map<String, String> card = readCard(item);
                if (card != null) {
                    list.add(card);
                }
            }
        }
        return list;
    }

    private Map<String, String> readCard(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            String color = GameEngineSupport.asString(map.get("color"), "");
            String value = GameEngineSupport.asString(map.get("value"), "");
            if (!color.isEmpty() && !value.isEmpty()) {
                return createCard(color, value);
            }
        }
        return null;
    }
}
