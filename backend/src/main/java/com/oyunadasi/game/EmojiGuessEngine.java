package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EmojiGuessEngine implements GameEngine {

    private static final int TOTAL_ROUNDS = 5;
    private static final int ROUND_SECONDS = 15;

    private record EmojiPuzzle(
            String category,
            String emojis,
            List<String> options,
            int correctOptionIndex
    ) {}

    private static final List<EmojiPuzzle> BUILTIN_PUZZLES = List.of(
            new EmojiPuzzle(
                    "Film",
                    "🦁👑🌅",
                    List.of("Aslan Kral", "Madagaskar", "Orman Kitabı", "Buz Devri"),
                    0
            ),
            new EmojiPuzzle(
                    "Film",
                    "🚢🧊💔",
                    List.of("Karayip Korsanları", "Titanik", "Pi'nin Yaşamı", "Kaptan Phillips"),
                    1
            ),
            new EmojiPuzzle(
                    "Film",
                    "🧙‍♂️💍🌋",
                    List.of("Harry Potter", "Narnia Günlükleri", "Yüzüklerin Efendisi", "Hobbit"),
                    2
            ),
            new EmojiPuzzle(
                    "Film",
                    "🕷️🏙️🕸️",
                    List.of("Batman", "Demir Adam", "Karınca Adam", "Örümcek Adam"),
                    3
            ),
            new EmojiPuzzle(
                    "Animasyon",
                    "🐟🔍🌊",
                    List.of("Kayıp Balık Nemo", "Köpekbalığı Hikayesi", "Küçük Deniz Kızı", "Moana"),
                    0
            ),
            new EmojiPuzzle(
                    "Film",
                    "⚡👓🦉",
                    List.of("Percy Jackson", "Harry Potter", "Fantastik Canavarlar", "Doktor Strange"),
                    1
            ),
            new EmojiPuzzle(
                    "Animasyon",
                    "❄️👭⛄",
                    List.of("Cesur", "Karmakarışık", "Karlar Ülkesi", "Buz Devri"),
                    2
            ),
            new EmojiPuzzle(
                    "Animasyon",
                    "🐼🥋🥟",
                    List.of("Mulan", "Karate Kid", "Şrek", "Kung Fu Panda"),
                    3
            ),
            new EmojiPuzzle(
                    "Animasyon",
                    "🧸🤠🚀",
                    List.of("Oyuncak Hikayesi", "İnanılmaz Aile", "Arabalar", "Yukarı Bak"),
                    0
            ),
            new EmojiPuzzle(
                    "Animasyon",
                    "🤖🌱🚀",
                    List.of("Büyük Kahraman 6", "WALL-E", "Demir Dev", "Yıldızlararası"),
                    1
            ),
            new EmojiPuzzle(
                    "Masal & Film",
                    "🍎👸🪞",
                    List.of("Külkedisi", "Uyuyan Güzel", "Pamuk Prenses", "Güzel ve Çirkin"),
                    2
            ),
            new EmojiPuzzle(
                    "Masal & Film",
                    "🎩🐇⏰",
                    List.of("Oz Büyücüsü", "Charlie'nin Çikolata Fabrikası", "Peter Pan", "Alis Harikalar Diyarında"),
                    3
            )
    );

    @Override
    public String gameCode() {
        return "EMOJI_GUESS";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<EmojiPuzzle> pool = new ArrayList<>(BUILTIN_PUZZLES);
        Collections.shuffle(pool);
        int rounds = Math.min(TOTAL_ROUNDS, pool.size());

        List<Map<String, Object>> selectedPuzzles = new ArrayList<>(rounds);
        for (int i = 0; i < rounds; i++) {
            EmojiPuzzle puzzle = pool.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", puzzle.category());
            item.put("emojis", puzzle.emojis());
            item.put("options", new ArrayList<>(puzzle.options()));
            item.put("correctOptionIndex", puzzle.correctOptionIndex());
            selectedPuzzles.add(item);
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, rounds, ROUND_SECONDS);
        session.setTurnUserId(null);
        session.getStateData().put("puzzles", selectedPuzzles);
        session.getStateData().put("answers", new LinkedHashMap<String, Integer>());
        session.getStateData().put("lastRoundCorrectIndex", null);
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
            throw new ApiException(HttpStatus.CONFLICT, "Emoji Bilmecesi sona erdi.");
        }

        if ("NEXT_ROUND".equalsIgnoreCase(actionType)) {
            if ("ROUND_END".equals(session.getPhase()) || isRoundExpired(session)) {
                return advanceRound(session);
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mevcut emoji bilmecesi henüz tamamlanmadı.");
        }

        if (!"SUBMIT_ANSWER".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Emoji Bilmecesi işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu tur için cevap süresi kapandı.");
        }

        int optionIndex = GameEngineSupport.asInt(payload != null ? payload.get("optionIndex") : null, -1);
        if (optionIndex < 0 || optionIndex > 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz şık seçimi.");
        }

        Map<String, Integer> answers = getAnswers(session);
        String key = String.valueOf(userId);
        if (answers.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu bilmeceyi zaten yanıtladınız.");
        }

        answers.put(key, optionIndex);
        session.getStateData().put("answers", answers);

        Map<String, Object> puzzle = currentPuzzle(session);
        int correctIndex = GameEngineSupport.asInt(puzzle.get("correctOptionIndex"), 0);
        if (optionIndex == correctIndex) {
            long elapsedSec = Math.max(0, (System.currentTimeMillis() - session.getRoundStartedAtEpochMs()) / 1000);
            int remainingSec = (int) Math.max(0, ROUND_SECONDS - elapsedSec);
            GameEngineSupport.addScore(session, userId, 100 + remainingSec * 5);
        }

        if (answers.size() >= session.getPlayerOrder().size()) {
            session.setPhase("ROUND_END");
            session.getStateData().put("lastRoundCorrectIndex", correctIndex);
            if (session.getRound() >= session.getMaxRounds()) {
                GameEngineSupport.finalizeByHighestScore(session);
            }
        }

        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Object> puzzle = currentPuzzle(session);
        Map<String, Integer> answers = getAnswers(session);

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("category", puzzle.get("category"));
        view.put("emojis", puzzle.get("emojis"));
        view.put("options", puzzle.get("options"));
        view.put("answeredUserIds", answers.keySet().stream().map(Long::valueOf).toList());
        view.put("myAnswer", answers.get(String.valueOf(viewerUserId)));

        if ("ACTIVE".equals(session.getPhase())) {
            view.put("correctOptionIndex", null);
        } else {
            view.put("correctOptionIndex", GameEngineSupport.asInt(puzzle.get("correctOptionIndex"), 0));
        }
        return view;
    }

    private GameSessionState advanceRound(GameSessionState session) {
        if (session.getRound() >= session.getMaxRounds()) {
            Map<String, Object> puzzle = currentPuzzle(session);
            session.getStateData().put("lastRoundCorrectIndex", puzzle.get("correctOptionIndex"));
            GameEngineSupport.finalizeByHighestScore(session);
            return session;
        }
        session.setRound(session.getRound() + 1);
        session.setPhase("ACTIVE");
        session.setRoundStartedAtEpochMs(System.currentTimeMillis());
        session.getStateData().put("answers", new LinkedHashMap<String, Integer>());
        session.getStateData().put("lastRoundCorrectIndex", null);
        return session;
    }

    private boolean isRoundExpired(GameSessionState session) {
        long elapsed = System.currentTimeMillis() - session.getRoundStartedAtEpochMs();
        return elapsed >= ROUND_SECONDS * 1000L;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> currentPuzzle(GameSessionState session) {
        Object raw = session.getStateData().get("puzzles");
        if (raw instanceof List<?> list && !list.isEmpty()) {
            int idx = Math.max(0, Math.min(session.getRound() - 1, list.size() - 1));
            Object item = list.get(idx);
            if (item instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
        }
        EmojiPuzzle fallback = BUILTIN_PUZZLES.get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("category", fallback.category());
        m.put("emojis", fallback.emojis());
        m.put("options", fallback.options());
        m.put("correctOptionIndex", fallback.correctOptionIndex());
        return m;
    }

    private Map<String, Integer> getAnswers(GameSessionState session) {
        Map<String, Integer> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("answers");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    result.put(String.valueOf(entry.getKey()), GameEngineSupport.asInt(entry.getValue(), -1));
                }
            }
        }
        return result;
    }
}
