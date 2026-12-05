package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class MemoryDuelEngine implements GameEngine {

    private static final List<String> CARD_ICONS = List.of("🌴", "🐢", "🦊", "🍍", "🐚", "⛵");

    @Override
    public String gameCode() {
        return "MEMORY_DUEL";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<String> deck = new ArrayList<>();
        for (String icon : CARD_ICONS) {
            deck.add(icon);
            deck.add(icon);
        }
        Collections.shuffle(deck);

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);
        session.getStateData().put("deck", deck);
        session.getStateData().put("matched", new ArrayList<>(Collections.nCopies(deck.size(), false)));
        session.getStateData().put("openedIndices", new ArrayList<Integer>());
        session.getStateData().put("mismatchPair", new ArrayList<Integer>());
        session.getStateData().put("moves", 0);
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
            throw new ApiException(HttpStatus.CONFLICT, "Hafıza Düellosu sona erdi.");
        }
        if (!"FLIP_CARD".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz kart hamlesi.");
        }
        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Kart açma sırası sizde değil.");
        }

        int index = GameEngineSupport.asInt(payload != null ? payload.get("index") : null, -1);
        List<String> deck = GameEngineSupport.asStringList(session.getStateData().get("deck"));
        if (index < 0 || index >= deck.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz kart numarası.");
        }

        List<Boolean> matched = GameEngineSupport.asBoolList(session.getStateData().get("matched"));
        List<Integer> opened = GameEngineSupport.asIntList(session.getStateData().get("openedIndices"));

        if (Boolean.TRUE.equals(matched.get(index)) || opened.contains(index)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu kart zaten açık.");
        }

        // Önceki eşleşmeyen çift göstergesini temizle
        session.getStateData().put("mismatchPair", new ArrayList<Integer>());

        opened.add(index);
        if (opened.size() == 1) {
            session.getStateData().put("openedIndices", opened);
            return session;
        }

        // 2. kart açıldı
        int moves = GameEngineSupport.asInt(session.getStateData().get("moves"), 0) + 1;
        session.getStateData().put("moves", moves);

        int firstIdx = opened.get(0);
        int secondIdx = opened.get(1);
        boolean isPairMatch = deck.get(firstIdx).equals(deck.get(secondIdx));

        if (isPairMatch) {
            matched.set(firstIdx, true);
            matched.set(secondIdx, true);
            session.getStateData().put("matched", matched);
            session.getStateData().put("openedIndices", new ArrayList<Integer>());
            GameEngineSupport.addScore(session, userId, 50);

            boolean allMatched = matched.stream().allMatch(Boolean::booleanValue);
            if (allMatched) {
                GameEngineSupport.finalizeByHighestScore(session);
            }
        } else {
            // Kısa süre görünmesi için mismatchPair'e koy ve sırayı sonraki oyuncuya geçir
            session.getStateData().put("mismatchPair", List.of(firstIdx, secondIdx));
            session.getStateData().put("openedIndices", new ArrayList<Integer>());
            List<Long> order = session.getPlayerOrder();
            int currentIdx = order.indexOf(userId);
            Long nextUser = order.get((currentIdx + 1) % order.size());
            session.setTurnUserId(nextUser);
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        List<String> deck = GameEngineSupport.asStringList(session.getStateData().get("deck"));
        List<Boolean> matched = GameEngineSupport.asBoolList(session.getStateData().get("matched"));
        List<Integer> opened = GameEngineSupport.asIntList(session.getStateData().get("openedIndices"));
        List<Integer> mismatchPair = GameEngineSupport.asIntList(session.getStateData().get("mismatchPair"));

        // Güvenlik: Yalnızca eşleşmiş, açık veya anlık gösterilen kartların yüzünü gönder!
        List<String> visibleCards = new ArrayList<>(deck.size());
        for (int i = 0; i < deck.size(); i++) {
            boolean visible = Boolean.TRUE.equals(matched.get(i))
                    || opened.contains(i)
                    || mismatchPair.contains(i);
            visibleCards.add(visible ? deck.get(i) : null);
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("cards", visibleCards);
        view.put("matched", matched);
        view.put("openedIndices", opened);
        view.put("mismatchPair", mismatchPair);
        view.put("moves", session.getStateData().get("moves"));
        return view;
    }
}
