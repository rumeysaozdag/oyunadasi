package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class TruthOrDareEngine implements GameEngine {

    private static final int ROUND_SECONDS = 90;
    private static final int MAX_RESPONSE_LENGTH = 300;
    private static final int MAX_HISTORY = 12;

    private static final List<String> TRUTH_PROMPTS = List.of(
            "Şimdiye kadar yaşadığın en komik tesadüf neydi?",
            "Çocukken çok korktuğun ama şimdi gülüp geçtiğin şey nedir?",
            "Bir günlüğüne görünmez olsan ilk ne yapardın?",
            "Telefonunda en çok zaman geçirdiğin uygulama hangisi?",
            "Hayatında yediğin en ilginç yemek neydi, tekrar yer miydin?",
            "Gizlice çok sevdiğin ama kimseye söylemediğin bir şarkı veya dizi var mı?",
            "Issız bir adaya düşsen yanına alacağın 3 şey ne olurdu?",
            "Bugüne kadar aldığın en güzel iltifat neydi?",
            "Bir süper gücün olsa hangisini seçerdin ve neden?",
            "En son ne zaman kahkahalarla güldün, sebebi neydi?",
            "Geçmişe gidip tek bir günü tekrar yaşayabilsen hangisini seçerdin?",
            "Odadaki herkesin bilmediği ilginç bir yeteneğin var mı?"
    );

    private static final List<String> DARE_PROMPTS = List.of(
            "En sevdiğin şarkının nakaratını duygulu bir şiir gibi yaz!",
            "Kendini bir süper kahraman gibi tanıtan 2 cümlelik epik bir konuşma yaz!",
            "Odadaki bir oyuncuya yaratıcı ve abartılı bir övgü mesajı gönder!",
            "Sadece 3 kelime kullanarak bu haftanın özetini yap!",
            "Bir kedi olsaydın sahibine ne derdin? Onun ağzından kısa bir mesaj yaz!",
            "En sevdiğin yemeğin reklam sloganını sanki TV sunucusuymuş gibi yaz!",
            "Hiç 'A' harfi kullanmadan en az 5 kelimelik anlamlı bir cümle kur!",
            "Gelecekteki kendine 2035 yılında okuması için kısa bir not bırak!",
            "Bir korsan kaptanı gibi konuşarak adaya hoş geldiniz mesajı yaz!",
            "Aklına gelen ilk 4 kelimeyle mini bir macera hikayesi uydur!",
            "Son izlediğin filmi veya diziyi adını vermeden 2 cümlede anlat!",
            "Kendin için havalı bir Oyun Adası lakabı uydur ve nedenini açıkla!"
    );

    @Override
    public String gameCode() {
        return "TRUTH_OR_DARE";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        int maxRounds = Math.max(1, room.getPlayers().size()) * 2;
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, maxRounds, ROUND_SECONDS);

        List<String> truthPool = new ArrayList<>(TRUTH_PROMPTS);
        List<String> darePool = new ArrayList<>(DARE_PROMPTS);
        Collections.shuffle(truthPool);
        Collections.shuffle(darePool);

        session.getStateData().put("truthPool", truthPool);
        session.getStateData().put("darePool", darePool);
        session.getStateData().put("truthCursor", 0);
        session.getStateData().put("dareCursor", 0);
        session.getStateData().put("hostUserId", room.getHostUserId());
        session.getStateData().put("history", new ArrayList<Map<String, Object>>());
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
            throw new ApiException(HttpStatus.CONFLICT, "Doğruluk mu Cesaret mi oyunu sona erdi.");
        }

        String action = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "";
        String step = GameEngineSupport.asString(session.getStateData().get("step"), "CHOOSE");
        Long activeUserId = session.getTurnUserId();

        switch (action) {
            case "CHOOSE_MODE" -> {
                if (!userId.equals(activeUserId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Seçim sırası sizde değil.");
                }
                if (!"CHOOSE".equals(step)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Bu tur için seçim zaten yapıldı.");
                }

                String mode = GameEngineSupport.asString(payload != null ? payload.get("mode") : null, "")
                        .trim()
                        .toUpperCase(Locale.ROOT);
                if (!"TRUTH".equals(mode) && !"DARE".equals(mode)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz seçim. TRUTH veya DARE seçmelisiniz.");
                }

                String prompt = drawNextPrompt(session, mode);
                session.getStateData().put("selectedMode", mode);
                session.getStateData().put("currentPrompt", prompt);
                session.getStateData().put("currentResponse", null);
                session.getStateData().put("votedUserIds", new ArrayList<Long>());
                session.getStateData().put("likesCount", 0);
                session.getStateData().put("step", "RESPOND");
                return session;
            }
            case "COMPLETE_PROMPT" -> {
                if (!userId.equals(activeUserId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yanıt sırası sizde değil.");
                }
                if (!"RESPOND".equals(step)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Önce Doğruluk veya Cesaret seçmelisiniz.");
                }

                String response = GameEngineSupport.asString(payload != null ? payload.get("response") : null, "").trim();
                if (response.isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Yanıt boş olamaz.");
                }
                if (response.length() > MAX_RESPONSE_LENGTH) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Yanıt en fazla 300 karakter olabilir.");
                }

                GameEngineSupport.addScore(session, userId, 40);
                session.getStateData().put("currentResponse", response);
                session.getStateData().put("votedUserIds", new ArrayList<Long>());
                session.getStateData().put("likesCount", 0);

                if (session.getPlayerOrder().size() <= 1) {
                    appendHistory(session, false);
                    return advanceOrFinish(session);
                }

                session.getStateData().put("step", "VOTE");
                return session;
            }
            case "SKIP_PROMPT" -> {
                if (!userId.equals(activeUserId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca sırası gelen oyuncu pas geçebilir.");
                }
                if ("VOTE".equals(step)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Yanıt zaten gönderildi, oylama sürüyor.");
                }

                appendHistory(session, true);
                return advanceOrFinish(session);
            }
            case "VOTE_AWESOME" -> {
                if (!"VOTE".equals(step)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Şu an oylama aşamasında değil.");
                }
                if (userId.equals(activeUserId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Kendi yanıtına oy veremezsin.");
                }

                List<Long> votedIds = asLongList(session.getStateData().get("votedUserIds"));
                if (votedIds.contains(userId)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Bu tur için zaten oy verdiniz.");
                }

                votedIds.add(userId);
                session.getStateData().put("votedUserIds", votedIds);

                boolean liked = isTruthy(payload != null ? payload.get("liked") : null);
                if (liked && activeUserId != null) {
                    GameEngineSupport.addScore(session, activeUserId, 15);
                    int likes = GameEngineSupport.asInt(session.getStateData().get("likesCount"), 0) + 1;
                    session.getStateData().put("likesCount", likes);
                }

                int expectedVoters = Math.max(1, session.getPlayerOrder().size() - 1);
                if (votedIds.size() >= expectedVoters) {
                    appendHistory(session, false);
                    return advanceOrFinish(session);
                }
                return session;
            }
            case "NEXT_ROUND" -> {
                if (!"VOTE".equals(step)) {
                    throw new ApiException(HttpStatus.CONFLICT, "Sonraki tura yalnızca oylama aşamasında geçilebilir.");
                }
                Long hostId = asLong(session.getStateData().get("hostUserId"));
                boolean isHost = hostId != null && hostId.equals(userId);
                if (!userId.equals(activeUserId) && !isHost) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Sonraki tura yalnızca aktif oyuncu veya oda sahibi geçebilir.");
                }
                appendHistory(session, false);
                return advanceOrFinish(session);
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Doğruluk mu Cesaret mi işlemi.");
        }
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        List<Long> votedIds = asLongList(session.getStateData().get("votedUserIds"));

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("activeUserId", session.getTurnUserId());
        view.put("step", session.getStateData().getOrDefault("step", "CHOOSE"));
        view.put("selectedMode", session.getStateData().get("selectedMode"));
        view.put("currentPrompt", session.getStateData().get("currentPrompt"));
        view.put("currentResponse", session.getStateData().get("currentResponse"));
        view.put("votedUserIds", votedIds);
        view.put("hasVoted", viewerUserId != null && votedIds.contains(viewerUserId));
        view.put("likesCount", GameEngineSupport.asInt(session.getStateData().get("likesCount"), 0));
        view.put("history", session.getStateData().getOrDefault("history", List.of()));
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
            int idx = (round - 1) % session.getPlayerOrder().size();
            session.setTurnUserId(session.getPlayerOrder().get(idx));
        }
        session.getStateData().put("step", "CHOOSE");
        session.getStateData().put("selectedMode", null);
        session.getStateData().put("currentPrompt", null);
        session.getStateData().put("currentResponse", null);
        session.getStateData().put("votedUserIds", new ArrayList<Long>());
        session.getStateData().put("likesCount", 0);
    }

    private String drawNextPrompt(GameSessionState session, String mode) {
        boolean isTruth = "TRUTH".equals(mode);
        String poolKey = isTruth ? "truthPool" : "darePool";
        String cursorKey = isTruth ? "truthCursor" : "dareCursor";
        List<String> fallback = isTruth ? TRUTH_PROMPTS : DARE_PROMPTS;

        List<String> pool = GameEngineSupport.asStringList(session.getStateData().get(poolKey));
        if (pool.isEmpty()) {
            pool = new ArrayList<>(fallback);
        }
        int cursor = GameEngineSupport.asInt(session.getStateData().get(cursorKey), 0);
        String prompt = pool.get(cursor % pool.size());
        session.getStateData().put(cursorKey, cursor + 1);
        return prompt;
    }

    @SuppressWarnings("unchecked")
    private void appendHistory(GameSessionState session, boolean skipped) {
        Object raw = session.getStateData().get("history");
        List<Map<String, Object>> history = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    history.add((Map<String, Object>) map);
                }
            }
        }

        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("round", session.getRound());
        entry.put("userId", session.getTurnUserId());
        entry.put("mode", session.getStateData().get("selectedMode"));
        entry.put("prompt", session.getStateData().get("currentPrompt"));
        entry.put("response", skipped ? null : session.getStateData().get("currentResponse"));
        entry.put("skipped", skipped);
        entry.put("likes", GameEngineSupport.asInt(session.getStateData().get("likesCount"), 0));
        history.add(0, entry);
        if (history.size() > MAX_HISTORY) {
            history = new ArrayList<>(history.subList(0, MAX_HISTORY));
        }
        session.getStateData().put("history", history);
    }

    private List<Long> asLongList(Object value) {
        List<Long> list = new ArrayList<>();
        if (value instanceof List<?> raw) {
            for (Object item : raw) {
                Long parsed = asLong(item);
                if (parsed != null) {
                    list.add(parsed);
                }
            }
        }
        return list;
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

    private boolean isTruthy(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            return Boolean.parseBoolean(s.trim());
        }
        return false;
    }
}
