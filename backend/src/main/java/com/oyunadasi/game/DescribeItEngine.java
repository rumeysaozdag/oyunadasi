package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DescribeItEngine implements GameEngine {

    private static final int ROUND_SECONDS = 60;
    private static final int MAX_CLUES_PER_ROUND = 40;
    private static final int MAX_CLUE_LENGTH = 160;
    private static final int MAX_RECENT_GUESSES = 25;

    private record CardItem(String word, List<String> forbidden) {}

    private static final List<CardItem> CARD_BANK = List.of(
            new CardItem("KAHVE", List.of("FİNCAN", "FAL", "SICAK")),
            new CardItem("PLAJ", List.of("DENİZ", "KUM", "GÜNEŞ")),
            new CardItem("PİZZA", List.of("PEYNİR", "HAMUR", "İTALYAN")),
            new CardItem("TELEFON", List.of("ARAMAK", "EKRAN", "MESAJ")),
            new CardItem("BİSİKLET", List.of("PEDAL", "TEKERLEK", "SÜRMEK")),
            new CardItem("SİNEMA", List.of("FİLM", "MISIR", "PERDE")),
            new CardItem("FUTBOL", List.of("TOP", "GOL", "KALE")),
            new CardItem("DONDURMA", List.of("SOĞUK", "KÜLAH", "YAZ")),
            new CardItem("KİTAP", List.of("OKUMAK", "SAYFA", "YAZAR")),
            new CardItem("UÇAK", List.of("PİLOT", "KANAT", "HAVALANMAK")),
            new CardItem("GİTAR", List.of("TEL", "MÜZİK", "ÇALMAK")),
            new CardItem("KEDİ", List.of("MİYAV", "PATİ", "TÜY")),
            new CardItem("ÇİKOLATA", List.of("TATLI", "KAKAO", "SÜT")),
            new CardItem("KÜTÜPHANE", List.of("KİTAP", "SESSİZ", "RAF")),
            new CardItem("YAĞMUR", List.of("BULUT", "ŞEMSİYE", "ISLAK")),
            new CardItem("PASTA", List.of("MUM", "KREMA", "KUTLAMA"))
    );

    @Override
    public String gameCode() {
        return "DESCRIBE_IT";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<CardItem> shuffled = new ArrayList<>(CARD_BANK);
        Collections.shuffle(shuffled);

        int maxRounds = Math.min(Math.max(1, room.getPlayers().size()), 4);
        List<Map<String, Object>> selectedCards = new ArrayList<>(maxRounds);
        for (int i = 0; i < maxRounds; i++) {
            CardItem item = shuffled.get(i % shuffled.size());
            Map<String, Object> cardMap = new LinkedHashMap<>();
            cardMap.put("word", item.word());
            cardMap.put("forbidden", new ArrayList<>(item.forbidden()));
            selectedCards.add(cardMap);
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, maxRounds, ROUND_SECONDS);
        session.getStateData().put("cards", selectedCards);
        session.getStateData().put("hostUserId", room.getHostUserId());
        session.getStateData().put("lastEvent", null);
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
            throw new ApiException(HttpStatus.CONFLICT, "Anlat Bakalım oyunu sona erdi.");
        }

        Long describerId = session.getTurnUserId();
        String action = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "";

        switch (action) {
            case "SEND_CLUE" -> {
                if (!userId.equals(describerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca anlatan oyuncu ipucu verebilir.");
                }
                String clue = GameEngineSupport.asString(payload != null ? payload.get("clue") : null, "").trim();
                if (clue.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "İpucu boş olamaz.");
                }
                if (clue.length() > MAX_CLUE_LENGTH) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "İpucu en fazla 160 karakter olabilir.");
                }

                Map<String, Object> card = currentCard(session);
                String secretWord = GameEngineSupport.asString(card.get("word"), "");
                List<String> forbiddenWords = GameEngineSupport.asStringList(card.get("forbidden"));

                String normalizedClue = normalizeTurkish(clue);
                String normalizedSecret = normalizeTurkish(secretWord);
                if (!normalizedSecret.isEmpty() && normalizedClue.contains(normalizedSecret)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Hedef kelime ipucunda kullanılamaz!");
                }
                for (String forbidden : forbiddenWords) {
                    String normalizedForbidden = normalizeTurkish(forbidden);
                    if (!normalizedForbidden.isEmpty() && normalizedClue.contains(normalizedForbidden)) {
                        throw new ApiException(
                                HttpStatus.BAD_REQUEST,
                                "Yasaklı kelime kullanılamaz: " + forbidden
                        );
                    }
                }

                List<Map<String, Object>> clues = getMapList(session.getStateData().get("clues"));
                if (clues.size() >= MAX_CLUES_PER_ROUND) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Bu tur için ipucu sınırına ulaşıldı.");
                }
                Map<String, Object> clueEntry = new LinkedHashMap<>();
                clueEntry.put("userId", userId);
                clueEntry.put("text", clue);
                clues.add(clueEntry);
                session.getStateData().put("clues", clues);
                return session;
            }
            case "GUESS_WORD" -> {
                if (userId.equals(describerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Anlatan oyuncu tahminde bulunamaz.");
                }
                String guess = GameEngineSupport.asString(payload != null ? payload.get("guess") : null, "").trim();
                if (guess.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Tahmin boş olamaz.");
                }

                Map<String, Object> card = currentCard(session);
                String secretWord = GameEngineSupport.asString(card.get("word"), "");
                boolean matched = normalizeTurkish(guess).equals(normalizeTurkish(secretWord));

                List<Map<String, Object>> guesses = getMapList(session.getStateData().get("recentGuesses"));
                Map<String, Object> guessEntry = new LinkedHashMap<>();
                guessEntry.put("userId", userId);
                guessEntry.put("text", matched ? "Doğru bildi!" : guess);
                guessEntry.put("correct", matched);
                guesses.add(guessEntry);
                if (guesses.size() > MAX_RECENT_GUESSES) {
                    guesses.remove(0);
                }
                session.getStateData().put("recentGuesses", guesses);

                if (matched) {
                    GameEngineSupport.addScore(session, userId, 110);
                    if (describerId != null) {
                        GameEngineSupport.addScore(session, describerId, 50);
                    }
                    session.getStateData().put(
                            "lastEvent",
                            "Doğru tahmin! Kelime '" + secretWord + "' idi (+110 / +50 puan)."
                    );
                    return advanceOrFinish(session);
                }
                return session;
            }
            case "NEXT_ROUND" -> {
                boolean expired = (System.currentTimeMillis() - session.getRoundStartedAtEpochMs()) >= ROUND_SECONDS * 1000L;
                Long hostId = asLong(session.getStateData().get("hostUserId"));
                boolean isHost = hostId != null && hostId.equals(userId);
                if (userId.equals(describerId) || (expired && isHost) || expired) {
                    String secretWord = GameEngineSupport.asString(currentCard(session).get("word"), "");
                    session.getStateData().put(
                            "lastEvent",
                            "Tur geçildi. Önceki kelime '" + secretWord + "' idi."
                    );
                    return advanceOrFinish(session);
                }
                throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca anlatan oyuncu turu sonlandırabilir.");
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Anlat Bakalım işlemi.");
        }
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Object> card = currentCard(session);
        String secretWord = GameEngineSupport.asString(card.get("word"), "");
        List<String> forbiddenWords = GameEngineSupport.asStringList(card.get("forbidden"));

        boolean isDescriber = viewerUserId != null && viewerUserId.equals(session.getTurnUserId());
        boolean reveal = "FINISHED".equals(session.getPhase()) || isDescriber;

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("describerUserId", session.getTurnUserId());
        view.put("secretWord", reveal ? secretWord : null);
        view.put("forbiddenWords", reveal ? forbiddenWords : List.of());
        view.put("wordLength", secretWord.length());
        view.put("clues", session.getStateData().getOrDefault("clues", List.of()));
        view.put("recentGuesses", session.getStateData().getOrDefault("recentGuesses", List.of()));
        view.put("lastEvent", session.getStateData().get("lastEvent"));
        return view;
    }

    private GameSessionState advanceOrFinish(GameSessionState session) {
        if (session.getRound() >= session.getMaxRounds()) {
            GameEngineSupport.finalizeByHighestScore(session);
            return session;
        }
        setupRound(session, session.getRound() + 1);
        return session;
    }

    private void setupRound(GameSessionState session, int round) {
        session.setRound(round);
        session.setPhase("ACTIVE");
        session.setRoundStartedAtEpochMs(System.currentTimeMillis());
        if (!session.getPlayerOrder().isEmpty()) {
            int describerIdx = (round - 1) % session.getPlayerOrder().size();
            session.setTurnUserId(session.getPlayerOrder().get(describerIdx));
        }
        session.getStateData().put("clues", new ArrayList<Map<String, Object>>());
        session.getStateData().put("recentGuesses", new ArrayList<Map<String, Object>>());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> currentCard(GameSessionState session) {
        List<Map<String, Object>> cards = (List<Map<String, Object>>) session.getStateData().get("cards");
        if (cards == null || cards.isEmpty()) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("word", "KAHVE");
            fallback.put("forbidden", List.of("FİNCAN", "FAL", "SICAK"));
            return fallback;
        }
        int idx = Math.max(0, Math.min(session.getRound() - 1, cards.size() - 1));
        return cards.get(idx);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getMapList(Object value) {
        if (value instanceof List<?> raw) {
            List<Map<String, Object>> list = new ArrayList<>(raw.size());
            for (Object item : raw) {
                if (item instanceof Map<?, ?> map) {
                    list.add((Map<String, Object>) map);
                }
            }
            return list;
        }
        return new ArrayList<>();
    }

    private Long asLong(Object value) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        if (value instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String normalizeTurkish(String text) {
        return text.trim()
                .toUpperCase(Locale.forLanguageTag("tr"))
                .replace('İ', 'I')
                .replace('Ş', 'S')
                .replace('Ğ', 'G')
                .replace('Ü', 'U')
                .replace('Ö', 'O')
                .replace('Ç', 'C');
    }
}
