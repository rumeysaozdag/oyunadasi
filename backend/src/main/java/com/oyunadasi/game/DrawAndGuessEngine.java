package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DrawAndGuessEngine implements GameEngine {

    private static final int ROUND_SECONDS = 60;
    private static final List<String> WORD_BANK = List.of(
            "PALMİYE", "KUM KALESİ", "DENİZ FENERİ", "YELKENLİ",
            "GÜNEŞ GÖZLÜĞÜ", "PİZZA", "ROKET", "PANDA",
            "GİTAR", "BİSİKLET", "KELEBEK", "DONDURMA",
            "KAKTÜS", "ASTRONOT", "HELİKOPTER", "PİRAMİT",
            "KÖPRÜ", "PENGUEN", "ŞEMSİYE", "KAMERA",
            "MİKROFON", "VOLKAN", "BALON", "KORSAN"
    );

    @Override
    public String gameCode() {
        return "DRAW_AND_GUESS";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<String> words = new ArrayList<>(WORD_BANK);
        Collections.shuffle(words);

        int rounds = Math.min(room.getPlayers().size(), 4);
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, rounds, ROUND_SECONDS);
        session.getStateData().put("words", words.subList(0, rounds));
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
            throw new ApiException(HttpStatus.CONFLICT, "Çiz ve Tahmin Et oyunu sona erdi.");
        }

        Long drawerId = session.getTurnUserId();
        String action = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "";

        switch (action) {
            case "DRAW_STROKE" -> {
                if (!userId.equals(drawerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca çizen oyuncu çizim yapabilir.");
                }
                if (payload == null) {
                    return session;
                }
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> strokes = (List<Map<String, Object>>) session.getStateData().get("strokes");
                if (strokes.size() < 600) {
                    Map<String, Object> stroke = new LinkedHashMap<>();
                    stroke.put("x0", GameEngineSupport.asDouble(payload.get("x0"), 0));
                    stroke.put("y0", GameEngineSupport.asDouble(payload.get("y0"), 0));
                    stroke.put("x1", GameEngineSupport.asDouble(payload.get("x1"), 0));
                    stroke.put("y1", GameEngineSupport.asDouble(payload.get("y1"), 0));
                    stroke.put("color", GameEngineSupport.asString(payload.get("color"), "#2D2A4F"));
                    stroke.put("width", GameEngineSupport.asInt(payload.get("width"), 4));
                    strokes.add(stroke);
                }
                return session;
            }
            case "CLEAR_CANVAS" -> {
                if (!userId.equals(drawerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca çizen oyuncu tahtayı temizleyebilir.");
                }
                session.getStateData().put("strokes", new ArrayList<Map<String, Object>>());
                return session;
            }
            case "GUESS_WORD" -> {
                if (userId.equals(drawerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Çizen oyuncu tahminde bulunamaz.");
                }
                String guess = GameEngineSupport.asString(payload != null ? payload.get("guess") : null, "").trim();
                if (guess.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Tahmin boş olamaz.");
                }

                @SuppressWarnings("unchecked")
                List<Long> guessedIds = (List<Long>) session.getStateData().get("guessedUserIds");
                if (guessedIds.contains(userId)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Kelimeyi zaten doğru bildiniz.");
                }

                String secretWord = currentWord(session);
                boolean matched = normalizeTurkish(guess).equals(normalizeTurkish(secretWord));

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> guesses = (List<Map<String, Object>>) session.getStateData().get("recentGuesses");
                Map<String, Object> guessEntry = new LinkedHashMap<>();
                guessEntry.put("userId", userId);
                guessEntry.put("text", matched ? "Doğru bildi!" : guess);
                guessEntry.put("correct", matched);
                guesses.add(guessEntry);
                if (guesses.size() > 20) {
                    guesses.remove(0);
                }

                if (matched) {
                    int bonus = guessedIds.isEmpty() ? 120 : 80;
                    guessedIds.add(userId);
                    GameEngineSupport.addScore(session, userId, bonus);
                    GameEngineSupport.addScore(session, drawerId, 40);

                    int totalGuessers = Math.max(1, session.getPlayerOrder().size() - 1);
                    if (guessedIds.size() >= totalGuessers) {
                        return advanceOrFinish(session);
                    }
                }
                return session;
            }
            case "NEXT_ROUND" -> {
                boolean expired = (System.currentTimeMillis() - session.getRoundStartedAtEpochMs()) >= ROUND_SECONDS * 1000L;
                if (userId.equals(drawerId) || expired) {
                    return advanceOrFinish(session);
                }
                throw new ApiException(HttpStatus.FORBIDDEN, "Tur henüz bitmedi.");
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz çizim oyunu işlemi.");
        }
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        String word = currentWord(session);
        boolean isDrawer = viewerUserId != null && viewerUserId.equals(session.getTurnUserId());
        boolean reveal = "FINISHED".equals(session.getPhase()) || isDrawer;

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("drawerUserId", session.getTurnUserId());
        view.put("wordHint", maskWord(word));
        view.put("secretWord", reveal ? word : null);
        view.put("strokes", session.getStateData().get("strokes"));
        view.put("guessedUserIds", session.getStateData().get("guessedUserIds"));
        view.put("recentGuesses", session.getStateData().get("recentGuesses"));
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
        int drawerIndex = (round - 1) % session.getPlayerOrder().size();
        session.setTurnUserId(session.getPlayerOrder().get(drawerIndex));
        session.getStateData().put("strokes", new ArrayList<Map<String, Object>>());
        session.getStateData().put("guessedUserIds", new ArrayList<Long>());
        session.getStateData().put("recentGuesses", new ArrayList<Map<String, Object>>());
    }

    private String currentWord(GameSessionState session) {
        List<String> words = GameEngineSupport.asStringList(session.getStateData().get("words"));
        int idx = Math.max(0, Math.min(session.getRound() - 1, words.size() - 1));
        return words.get(idx);
    }

    private String maskWord(String word) {
        StringBuilder sb = new StringBuilder();
        for (char c : word.toCharArray()) {
            sb.append(c == ' ' ? "  " : "_ ");
        }
        return sb.toString().trim();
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
