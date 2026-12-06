package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Component
public class HotPotatoEngine implements GameEngine {

    private static final int INITIAL_LIVES = 3;
    private static final int MAX_ROUNDS = 6;
    private static final long MIN_FUSE_MS = 10_000L;
    private static final long MAX_FUSE_MS = 16_000L;
    private static final long MIN_GRACE_MS = 2_000L;
    private static final int MIN_WORD_LENGTH = 3;
    private static final int MAX_WORD_LENGTH = 30;
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final Pattern TURKISH_LETTERS_ONLY = Pattern.compile("^[A-ZÇĞİÖŞÜ]+$");

    private static final List<String> SYLLABLES = List.of(
            "AR", "EL", "KA", "BA", "SA",
            "MA", "TA", "DE", "KO", "LA",
            "RA", "AL", "AK", "OR", "İN"
    );

    @Override
    public String gameCode() {
        return "HOT_POTATO";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, MAX_ROUNDS, 16);

        Map<String, Integer> lives = new LinkedHashMap<>();
        for (Long playerId : session.getPlayerOrder()) {
            lives.put(String.valueOf(playerId), INITIAL_LIVES);
        }

        String syllable = pickRandomSyllable(null);
        long now = System.currentTimeMillis();
        long fuseMs = randomFuseMs();

        session.getStateData().put("lives", lives);
        session.getStateData().put("syllable", syllable);
        session.getStateData().put("usedWords", new ArrayList<String>());
        session.getStateData().put("cycleStartedAtEpochMs", now);
        session.getStateData().put("explodeAtEpochMs", now + fuseMs);
        session.getStateData().put("fuseDurationMs", fuseMs);
        session.getStateData().put(
                "lastEvent",
                "Bomba ateşlendi! '" + syllable + "' hecesini içeren bir kelime yaz!"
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
        if ("FINISHED".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bomba Patlamadan oyunu sona erdi.");
        }

        String action = actionType != null ? actionType.trim().toUpperCase(Locale.ROOT) : "";

        if ("CHECK_EXPLODE".equals(action)) {
            if (!"ACTIVE".equals(session.getPhase())) {
                return session;
            }
            long now = System.currentTimeMillis();
            long explodeAt = asLong(session.getStateData().get("explodeAtEpochMs"), 0L);
            if (explodeAt > 0L && now >= explodeAt) {
                triggerExplosion(session);
            }
            return session;
        }

        if (!"PASS_BOMB".equals(action)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Bomba Patlamadan işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Oyun şu anda aktif değil.");
        }

        if (!userId.equals(session.getTurnUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bomba şu anda sizde değil!");
        }

        long now = System.currentTimeMillis();
        long explodeAt = asLong(session.getStateData().get("explodeAtEpochMs"), 0L);
        if (explodeAt > 0L && now >= explodeAt) {
            triggerExplosion(session);
            return session;
        }

        String rawWord = GameEngineSupport.asString(payload != null ? payload.get("word") : null, "").trim();
        if (rawWord.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime boş olamaz.");
        }

        String normalizedWord = toTurkishUpper(rawWord);
        if (normalizedWord.length() < MIN_WORD_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime en az 3 harfli olmalıdır.");
        }
        if (normalizedWord.length() > MAX_WORD_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kelime en fazla 30 harfli olabilir.");
        }
        if (!TURKISH_LETTERS_ONLY.matcher(normalizedWord).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Kelime yalnızca Türkçe harflerden oluşmalıdır (boşluk veya rakam kullanılamaz)."
            );
        }

        List<String> usedWords = GameEngineSupport.asStringList(session.getStateData().get("usedWords"));
        if (usedWords.contains(normalizedWord)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Bu kelime daha önce kullanıldı!");
        }

        String currentSyllable = toTurkishUpper(GameEngineSupport.asString(session.getStateData().get("syllable"), "AR"));
        if (!normalizedWord.contains(currentSyllable)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Kelime '" + currentSyllable + "' hecesini içermelidir!"
            );
        }

        GameEngineSupport.addScore(session, userId, 25);
        usedWords.add(normalizedWord);
        session.getStateData().put("usedWords", usedWords);

        Map<String, Integer> lives = getLives(session);
        Long nextHolder = findNextAlivePlayer(session.getPlayerOrder(), lives, userId);
        session.setTurnUserId(nextHolder);

        String nextSyllable = pickRandomSyllable(currentSyllable);
        session.getStateData().put("syllable", nextSyllable);

        if (explodeAt - now < MIN_GRACE_MS) {
            long newExplodeAt = now + MIN_GRACE_MS;
            long cycleStart = asLong(session.getStateData().get("cycleStartedAtEpochMs"), now);
            session.getStateData().put("explodeAtEpochMs", newExplodeAt);
            session.getStateData().put("fuseDurationMs", Math.max(1L, newExplodeAt - cycleStart));
        }

        session.getStateData().put(
                "lastEvent",
                normalizedWord + " (+25 puan)! Bomba paslandı — Yeni hece: " + nextSyllable
        );
        return session;
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        Map<String, Integer> lives = getLives(session);
        List<String> usedWords = GameEngineSupport.asStringList(session.getStateData().get("usedWords"));

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("syllable", session.getStateData().get("syllable"));
        view.put("lives", lives);
        view.put("usedWords", usedWords);
        view.put("holderUserId", session.getTurnUserId());
        view.put("lastEvent", session.getStateData().get("lastEvent"));
        view.put("fuseLevel", computeFuseLevel(session));
        return view;
    }

    private void triggerExplosion(GameSessionState session) {
        Map<String, Integer> lives = getLives(session);
        Long holderId = session.getTurnUserId();

        if (holderId != null) {
            String holderKey = String.valueOf(holderId);
            int remainingLives = Math.max(0, lives.getOrDefault(holderKey, INITIAL_LIVES) - 1);
            lives.put(holderKey, remainingLives);
            session.getStateData().put("lives", lives);
        }

        List<Long> alivePlayers = new ArrayList<>();
        for (Long playerId : session.getPlayerOrder()) {
            if (lives.getOrDefault(String.valueOf(playerId), 0) > 0) {
                alivePlayers.add(playerId);
            }
        }

        if (alivePlayers.size() <= 1) {
            session.getStateData().put("lastEvent", "💥 BOOM! Bomba patladı ve oyun sona erdi!");
            if (alivePlayers.size() == 1) {
                session.setPhase("FINISHED");
                session.setTurnUserId(null);
                session.setWinnerUserId(alivePlayers.get(0));
                session.setDraw(false);
            } else {
                GameEngineSupport.finalizeByHighestScore(session);
            }
            return;
        }

        if (session.getRound() >= session.getMaxRounds()) {
            session.getStateData().put("lastEvent", "💥 BOOM! Son bomba patladı — En yüksek puanlı oyuncu kazanır!");
            GameEngineSupport.finalizeByHighestScore(session);
            return;
        }

        session.setRound(session.getRound() + 1);
        Long nextHolder = findNextAlivePlayer(session.getPlayerOrder(), lives, holderId);
        session.setTurnUserId(nextHolder);

        String prevSyllable = GameEngineSupport.asString(session.getStateData().get("syllable"), null);
        String nextSyllable = pickRandomSyllable(prevSyllable);
        long now = System.currentTimeMillis();
        long fuseMs = randomFuseMs();

        session.setRoundStartedAtEpochMs(now);
        session.getStateData().put("syllable", nextSyllable);
        session.getStateData().put("cycleStartedAtEpochMs", now);
        session.getStateData().put("explodeAtEpochMs", now + fuseMs);
        session.getStateData().put("fuseDurationMs", fuseMs);
        session.getStateData().put(
                "lastEvent",
                "💥 BOOM! Bomba patladı! Tur " + session.getRound() + " başladı — Yeni hece: " + nextSyllable
        );
    }

    private String computeFuseLevel(GameSessionState session) {
        if (!"ACTIVE".equals(session.getPhase())) {
            return "CALM";
        }
        long now = System.currentTimeMillis();
        long cycleStart = asLong(session.getStateData().get("cycleStartedAtEpochMs"), now);
        long explodeAt = asLong(session.getStateData().get("explodeAtEpochMs"), now + MIN_FUSE_MS);
        long totalMs = Math.max(1L, explodeAt - cycleStart);
        long elapsedMs = Math.max(0L, now - cycleStart);
        double fraction = (double) elapsedMs / (double) totalMs;

        if (fraction >= 0.70 || (explodeAt - now) <= 3_000L) {
            return "CRITICAL";
        }
        if (fraction >= 0.38) {
            return "WARNING";
        }
        return "CALM";
    }

    private Long findNextAlivePlayer(List<Long> order, Map<String, Integer> lives, Long currentUserId) {
        if (order == null || order.isEmpty()) {
            return null;
        }
        int currentIdx = currentUserId != null ? order.indexOf(currentUserId) : -1;
        for (int offset = 1; offset <= order.size(); offset++) {
            Long candidate = order.get((currentIdx + offset) % order.size());
            if (lives.getOrDefault(String.valueOf(candidate), 0) > 0) {
                return candidate;
            }
        }
        return order.get(0);
    }

    private Map<String, Integer> getLives(GameSessionState session) {
        Map<String, Integer> result = new LinkedHashMap<>();
        Object raw = session.getStateData().get("lives");
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(String.valueOf(entry.getKey()), GameEngineSupport.asInt(entry.getValue(), 0));
                }
            }
        }
        if (result.isEmpty()) {
            for (Long playerId : session.getPlayerOrder()) {
                result.put(String.valueOf(playerId), INITIAL_LIVES);
            }
        }
        return result;
    }

    private String pickRandomSyllable(String exclude) {
        if (SYLLABLES.size() <= 1) {
            return SYLLABLES.get(0);
        }
        String picked;
        int attempts = 0;
        do {
            picked = SYLLABLES.get(ThreadLocalRandom.current().nextInt(SYLLABLES.size()));
            attempts++;
        } while (picked.equals(exclude) && attempts < 8);
        return picked;
    }

    private long randomFuseMs() {
        return ThreadLocalRandom.current().nextLong(MIN_FUSE_MS, MAX_FUSE_MS + 1L);
    }

    private long asLong(Object value, long fallback) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        if (value instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private String toTurkishUpper(String raw) {
        return raw.trim().toUpperCase(TR_LOCALE);
    }
}
