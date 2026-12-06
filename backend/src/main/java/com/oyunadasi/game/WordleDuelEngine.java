package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class WordleDuelEngine implements GameEngine {

    public static final int WORD_LENGTH = 5;
    public static final int MAX_ATTEMPTS = 6;
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr");

    private static final List<String> WORD_BANK = List.of(
            "DENİZ", "GÜNEŞ", "DALGA", "YUNUS", "MARTI",
            "ÇİÇEK", "MÜZİK", "KİTAP", "KALEM", "BULUT",
            "YILAN", "LİMAN", "ORMAN", "ŞARKI", "KAĞIT",
            "MASAL", "PASTA", "MEYVE", "KAHVE", "SAHİL"
    );

    @Override
    public String gameCode() {
        return "WORDLE_DUEL";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        int count = room.getPlayers().size();
        if (count < 2 || count > 4) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Wordle Düellosu 2 ile 4 oyuncu arasında oynanır.");
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, 0);
        session.setTurnUserId(null); // Herkes eş zamanlı tahmin gönderir.

        String secretWord = WORD_BANK.get(ThreadLocalRandom.current().nextInt(WORD_BANK.size()));

        Map<String, List<Map<String, Object>>> guesses = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            guesses.put(String.valueOf(playerId), new ArrayList<>());
        }

        session.getStateData().put("secretWord", secretWord);
        session.getStateData().put("hostUserId", room.getHostUserId());
        session.getStateData().put("guesses", guesses);
        session.getStateData().put("solvedOrder", new ArrayList<Long>());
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
        if (userId == null || !session.getPlayerOrder().contains(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu oyunun katılımcısı değilsiniz.");
        }

        if ("FINISH_ROUND".equalsIgnoreCase(actionType)) {
            return handleFinishRound(session, userId);
        }

        if (!"SUBMIT_GUESS".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Wordle Düellosu hamlesi.");
        }

        Map<String, List<Map<String, Object>>> guesses = readGuesses(session);
        List<Long> solvedOrder = readSolvedOrder(session);
        String playerKey = String.valueOf(userId);
        List<Map<String, Object>> playerGuesses = guesses.computeIfAbsent(playerKey, k -> new ArrayList<>());

        if (solvedOrder.contains(userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Kelimeyi zaten doğru tahmin ettiniz.");
        }
        if (playerGuesses.size() >= MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.CONFLICT, "Tüm tahmin haklarınızı kullandınız.");
        }

        String rawWord = GameEngineSupport.asString(payload != null ? payload.get("word") : null, "");
        String displayWord = normalizeTurkishUpper(rawWord);
        if (displayWord.length() != WORD_LENGTH || !isAllLetters(displayWord)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tahmin tam olarak 5 harften oluşmalıdır.");
        }

        String secretWord = GameEngineSupport.asString(session.getStateData().get("secretWord"), WORD_BANK.get(0));
        List<String> statuses = evaluateGuess(secretWord, displayWord);

        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("word", displayWord);
        entry.put("statuses", statuses);
        playerGuesses.add(entry);
        session.getStateData().put("guesses", guesses);

        boolean solved = statuses.stream().allMatch("CORRECT"::equals);
        if (solved) {
            solvedOrder.add(userId);
            session.getStateData().put("solvedOrder", solvedOrder);

            int attempts = playerGuesses.size();
            int remaining = Math.max(0, MAX_ATTEMPTS - attempts);
            int rank = solvedOrder.size();
            int score;
            if (rank == 1) {
                score = 150 + remaining * 15;
            } else if (rank == 2) {
                score = 100 + remaining * 10;
            } else {
                score = 60 + remaining * 10;
            }
            GameEngineSupport.addScore(session, userId, score);
        }

        boolean everyoneDone = session.getPlayerOrder().stream().allMatch(pid -> {
            List<Map<String, Object>> pGuesses = guesses.getOrDefault(String.valueOf(pid), List.of());
            return solvedOrder.contains(pid) || pGuesses.size() >= MAX_ATTEMPTS;
        });

        if (everyoneDone) {
            GameEngineSupport.finalizeByHighestScore(session);
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, List<Map<String, Object>>> guesses = readGuesses(session);
        List<Long> solvedOrder = readSolvedOrder(session);

        boolean isParticipant = viewerUserId != null && session.getPlayerOrder().contains(viewerUserId);
        List<Map<String, Object>> myGuesses = isParticipant
                ? copyGuessList(guesses.getOrDefault(String.valueOf(viewerUserId), List.of()))
                : List.of();

        Map<String, Map<String, Object>> playerProgress = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            String key = String.valueOf(playerId);
            int attempts = guesses.getOrDefault(key, List.of()).size();
            boolean solved = solvedOrder.contains(playerId);
            boolean done = solved || attempts >= MAX_ATTEMPTS;

            Map<String, Object> progress = new LinkedHashMap<>();
            progress.put("attempts", attempts);
            progress.put("solved", solved);
            progress.put("done", done);
            playerProgress.put(key, progress);
        }

        boolean viewerDone = isParticipant && (solvedOrder.contains(viewerUserId) || myGuesses.size() >= MAX_ATTEMPTS);
        boolean revealSecret = "FINISHED".equals(session.getPhase()) || viewerDone;

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("wordLength", WORD_LENGTH);
        view.put("maxAttempts", MAX_ATTEMPTS);
        view.put("myGuesses", myGuesses);
        view.put("playerProgress", playerProgress);
        view.put("secretWord", revealSecret ? session.getStateData().get("secretWord") : null);
        return view;
    }

    private GameSessionState handleFinishRound(GameSessionState session, Long userId) {
        List<Long> solvedOrder = readSolvedOrder(session);
        if (solvedOrder.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Turu erken bitirmek için en az bir oyuncunun kelimeyi çözmesi gerekir.");
        }

        Long hostUserId = readHostUserId(session);
        boolean isHost = hostUserId != null && hostUserId.equals(userId);
        boolean isSolved = solvedOrder.contains(userId);
        if (!isHost && !isSolved) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Turu yalnızca oda sahibi veya kelimeyi çözen oyuncu sonlandırabilir.");
        }

        GameEngineSupport.finalizeByHighestScore(session);
        return session;
    }

    private String normalizeTurkishUpper(String raw) {
        if (raw == null) {
            return "";
        }
        String nfc = Normalizer.normalize(raw.trim(), Normalizer.Form.NFC);
        String upper = nfc.toUpperCase(TR_LOCALE);
        return Normalizer.normalize(upper, Normalizer.Form.NFC);
    }

    private boolean isAllLetters(String word) {
        for (int i = 0; i < word.length(); i++) {
            if (!Character.isLetter(word.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private char foldTurkishChar(char ch) {
        return switch (ch) {
            case 'İ', 'I' -> 'I';
            case 'Ş' -> 'S';
            case 'Ğ' -> 'G';
            case 'Ü' -> 'U';
            case 'Ö' -> 'O';
            case 'Ç' -> 'C';
            default -> ch;
        };
    }

    private List<String> evaluateGuess(String secretWord, String guessWord) {
        String normalizedSecret = normalizeTurkishUpper(secretWord);
        char[] secretChars = new char[WORD_LENGTH];
        char[] guessChars = new char[WORD_LENGTH];

        for (int i = 0; i < WORD_LENGTH; i++) {
            secretChars[i] = foldTurkishChar(normalizedSecret.charAt(i));
            guessChars[i] = foldTurkishChar(guessWord.charAt(i));
        }

        String[] statuses = new String[WORD_LENGTH];
        Map<Character, Integer> remainingCounts = new HashMap<>();

        // 1. Geçiş: Doğru konumdaki harfleri işaretle
        for (int i = 0; i < WORD_LENGTH; i++) {
            if (guessChars[i] == secretChars[i]) {
                statuses[i] = "CORRECT";
            } else {
                statuses[i] = "ABSENT";
                remainingCounts.merge(secretChars[i], 1, Integer::sum);
            }
        }

        // 2. Geçiş: Yanlış konumdaki mevcut harfleri frekans sınırına göre işaretle
        for (int i = 0; i < WORD_LENGTH; i++) {
            if (!"CORRECT".equals(statuses[i])) {
                int count = remainingCounts.getOrDefault(guessChars[i], 0);
                if (count > 0) {
                    statuses[i] = "PRESENT";
                    remainingCounts.put(guessChars[i], count - 1);
                }
            }
        }

        return new ArrayList<>(Arrays.asList(statuses));
    }

    private Long readHostUserId(GameSessionState session) {
        Object raw = session.getStateData().get("hostUserId");
        if (raw instanceof Number num) {
            return num.longValue();
        }
        if (raw instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return session.getPlayerOrder().isEmpty() ? null : session.getPlayerOrder().get(0);
    }

    private List<Long> readSolvedOrder(GameSessionState session) {
        List<Long> result = new ArrayList<>();
        Object raw = session.getStateData().get("solvedOrder");
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Number num) {
                    result.add(num.longValue());
                } else if (item instanceof String str) {
                    try {
                        result.add(Long.parseLong(str.trim()));
                    } catch (NumberFormatException ignored) {
                        // Geçersiz kaydı atla
                    }
                }
            }
        }
        return result;
    }

    private Map<String, List<Map<String, Object>>> readGuesses(GameSessionState session) {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("guesses");
        if (raw instanceof Map<?, ?> outer) {
            for (Map.Entry<?, ?> entry : outer.entrySet()) {
                List<Map<String, Object>> playerList = new ArrayList<>();
                if (entry.getValue() instanceof List<?> rawList) {
                    for (Object item : rawList) {
                        if (item instanceof Map<?, ?> rawGuess) {
                            Map<String, Object> guessMap = new LinkedHashMap<>();
                            guessMap.put("word", GameEngineSupport.asString(rawGuess.get("word"), ""));
                            guessMap.put("statuses", GameEngineSupport.asStringList(rawGuess.get("statuses")));
                            playerList.add(guessMap);
                        }
                    }
                }
                result.put(String.valueOf(entry.getKey()), playerList);
            }
        }
        return result;
    }

    private List<Map<String, Object>> copyGuessList(List<Map<String, Object>> source) {
        List<Map<String, Object>> copy = new ArrayList<>(source.size());
        for (Map<String, Object> item : source) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("word", item.get("word"));
            entry.put("statuses", GameEngineSupport.asStringList(item.get("statuses")));
            copy.add(entry);
        }
        return copy;
    }
}
