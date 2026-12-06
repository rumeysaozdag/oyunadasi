package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Component
public class WordChainEngine implements GameEngine {

    private static final int MAX_ROUNDS = 8;
    private static final int ROUND_SECONDS = 30;
    private static final int MIN_WORD_LENGTH = 3;
    private static final int MAX_WORD_LENGTH = 30;
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final Pattern TURKISH_LETTERS_ONLY = Pattern.compile("^[A-ZÇĞİÖŞÜ]+$");

    private static final List<String> SEED_WORDS = List.of(
            "ADA", "PALMİYE", "DENİZ", "GÜNEŞ", "YELKEN"
    );

    @Override
    public String gameCode() {
        return "WORD_CHAIN";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        String seedWord = SEED_WORDS.get(ThreadLocalRandom.current().nextInt(SEED_WORDS.size()));
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, MAX_ROUNDS, ROUND_SECONDS);

        List<Map<String, Object>> chain = new ArrayList<>();
        Map<String, Object> seedEntry = new LinkedHashMap<>();
        seedEntry.put("userId", null);
        seedEntry.put("word", seedWord);
        chain.add(seedEntry);

        List<String> usedWords = new ArrayList<>();
        usedWords.add(toTurkishUpper(seedWord));

        session.getStateData().put("chain", chain);
        session.getStateData().put("usedWords", usedWords);
        session.getStateData().put("passStreak", 0);
        session.getStateData().put("turnIndex", 0);
        session.getStateData().put("lastEvent", "Başlangıç kelimesi: " + seedWord);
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
            throw new ApiException(HttpStatus.CONFLICT, "Kelime Zinciri oyunu sona erdi.");
        }

        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Sıra sizde değil.");
        }

        String action = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "";

        switch (action) {
            case "SUBMIT_WORD" -> {
                String rawWord = GameEngineSupport.asString(payload != null ? payload.get("word") : null, "").trim();
                if (rawWord.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime boş olamaz.");
                }

                String cleaned = toTurkishUpper(rawWord);
                if (cleaned.length() < MIN_WORD_LENGTH) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime en az 3 harfli olmalıdır.");
                }
                if (cleaned.length() > MAX_WORD_LENGTH) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime en fazla 30 harfli olabilir.");
                }
                if (!TURKISH_LETTERS_ONLY.matcher(cleaned).matches()) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Kelime yalnızca Türkçe harflerden oluşmalıdır (boşluk veya rakam kullanılamaz)."
                    );
                }

                List<Map<String, Object>> chain = getChain(session);
                String lastWord = lastWordOf(chain);
                String requiredLetter = lastLetterOf(lastWord);
                String firstLetter = cleaned.substring(0, 1);

                if (!requiredLetter.equals(firstLetter)) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Kelime '" + requiredLetter + "' harfi ile başlamalıdır."
                    );
                }

                List<String> usedWords = GameEngineSupport.asStringList(session.getStateData().get("usedWords"));
                if (usedWords.contains(cleaned)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Bu kelime zincirde zaten kullanıldı.");
                }

                int points = 25 + cleaned.length() * 3;
                GameEngineSupport.addScore(session, userId, points);

                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("userId", userId);
                entry.put("word", cleaned);
                chain.add(entry);
                usedWords.add(cleaned);

                session.getStateData().put("chain", chain);
                session.getStateData().put("usedWords", usedWords);
                session.getStateData().put("passStreak", 0);
                session.getStateData().put("lastEvent", cleaned + " eklendi (+" + points + " puan)");

                int addedWordsCount = chain.size() - 1;
                if (addedWordsCount >= session.getMaxRounds()) {
                    session.setRound(session.getMaxRounds());
                    GameEngineSupport.finalizeByHighestScore(session);
                    return session;
                }

                session.setRound(Math.min(session.getMaxRounds(), addedWordsCount + 1));
                advanceTurn(session);
                return session;
            }
            case "PASS_TURN" -> {
                int currentScore = session.getScores().getOrDefault(userId, 0);
                session.getScores().put(userId, Math.max(0, currentScore - 10));

                int passStreak = GameEngineSupport.asInt(session.getStateData().get("passStreak"), 0) + 1;
                session.getStateData().put("passStreak", passStreak);

                int playerCount = Math.max(1, session.getPlayerOrder().size());
                if (passStreak >= playerCount) {
                    session.getStateData().put(
                            "lastEvent",
                            "Tüm oyuncular üst üste pas geçti. Oyun tamamlandı!"
                    );
                    GameEngineSupport.finalizeByHighestScore(session);
                    return session;
                }

                session.getStateData().put("lastEvent", "Pas geçildi (-10 puan).");
                advanceTurn(session);
                return session;
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Kelime Zinciri işlemi.");
        }
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        List<Map<String, Object>> chain = getChain(session);
        String currentWord = lastWordOf(chain);
        String requiredLetter = lastLetterOf(currentWord);

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("currentWord", currentWord);
        view.put("requiredLetter", requiredLetter);
        view.put("chain", chain);
        view.put("wordsAdded", Math.max(0, chain.size() - 1));
        view.put("passStreak", GameEngineSupport.asInt(session.getStateData().get("passStreak"), 0));
        view.put("lastEvent", session.getStateData().get("lastEvent"));
        return view;
    }

    private void advanceTurn(GameSessionState session) {
        List<Long> order = session.getPlayerOrder();
        if (order.isEmpty()) {
            return;
        }
        int turnIndex = GameEngineSupport.asInt(session.getStateData().get("turnIndex"), 0);
        int nextIndex = (turnIndex + 1) % order.size();
        session.getStateData().put("turnIndex", nextIndex);
        session.setTurnUserId(order.get(nextIndex));
        session.setRoundStartedAtEpochMs(System.currentTimeMillis());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getChain(GameSessionState session) {
        Object raw = session.getStateData().get("chain");
        if (raw instanceof List<?> list) {
            List<Map<String, Object>> result = new ArrayList<>(list.size());
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    result.add((Map<String, Object>) map);
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    private String lastWordOf(List<Map<String, Object>> chain) {
        if (chain.isEmpty()) {
            return "ADA";
        }
        Map<String, Object> last = chain.get(chain.size() - 1);
        return toTurkishUpper(GameEngineSupport.asString(last.get("word"), "ADA"));
    }

    private String lastLetterOf(String word) {
        if (word == null || word.isEmpty()) {
            return "A";
        }
        return word.substring(word.length() - 1);
    }

    private String toTurkishUpper(String raw) {
        return raw.trim().toUpperCase(TR_LOCALE);
    }
}
