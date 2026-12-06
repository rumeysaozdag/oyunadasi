package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class SecretTraitorEngine implements GameEngine {

    private static final int ROUND_SECONDS = 90;
    private static final int MAX_CLUE_LENGTH = 80;

    private static final List<String> ISLAND_LOCATIONS = List.of(
            "PLAJ",
            "DENİZ FENERİ",
            "KORSAN GEMİSİ",
            "PALMİYE ORMANI",
            "VOLKAN",
            "LİMAN",
            "SU ALTI MAĞARASI",
            "ADA PAZARI"
    );

    @Override
    public String gameCode() {
        return "SECRET_TRAITOR";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        GameSessionState session = GameEngineSupport.baseSession(room, matchId, 1, ROUND_SECONDS);
        session.setTurnUserId(null); // Herkes eş zamanlı ipucu verir ve oylar

        List<Long> players = session.getPlayerOrder();
        Long traitorUserId = players.isEmpty()
                ? null
                : players.get(ThreadLocalRandom.current().nextInt(players.size()));
        String secretLocation = ISLAND_LOCATIONS.get(ThreadLocalRandom.current().nextInt(ISLAND_LOCATIONS.size()));

        session.getStateData().put("step", "CLUES");
        session.getStateData().put("traitorUserId", traitorUserId);
        session.getStateData().put("secretLocation", secretLocation);
        session.getStateData().put("clues", new LinkedHashMap<String, String>());
        session.getStateData().put("votes", new LinkedHashMap<String, Long>());
        session.getStateData().put("eliminatedUserId", null);
        session.getStateData().put("traitorCaught", null);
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
            throw new ApiException(HttpStatus.CONFLICT, "Gizli Hain oyunu sona erdi.");
        }

        if (!session.getPlayerOrder().contains(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu odadaki aktif oyunculardan değilsiniz.");
        }

        String action = actionType != null ? actionType.trim().toUpperCase(Locale.ROOT) : "";
        String step = GameEngineSupport.asString(session.getStateData().get("step"), "CLUES");

        return switch (action) {
            case "SUBMIT_CLUE" -> handleSubmitClue(session, userId, step, payload);
            case "CAST_VOTE" -> handleCastVote(session, userId, step, payload);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz Gizli Hain işlemi.");
        };
    }

    private GameSessionState handleSubmitClue(
            GameSessionState session,
            Long userId,
            String step,
            Map<String, Object> payload
    ) {
        if (!"CLUES".equals(step)) {
            throw new ApiException(HttpStatus.CONFLICT, "İpucu aşaması tamamlandı, oylama devam ediyor.");
        }

        String clue = GameEngineSupport.asString(payload != null ? payload.get("clue") : null, "").trim();
        if (clue.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Lütfen kısa bir ipucu yazın.");
        }
        if (clue.length() > MAX_CLUE_LENGTH) {
            clue = clue.substring(0, MAX_CLUE_LENGTH).trim();
        }

        Map<String, String> clues = getCluesMap(session);
        String key = String.valueOf(userId);
        if (clues.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "İpucunuzu zaten gönderdiniz.");
        }

        clues.put(key, clue);
        session.getStateData().put("clues", clues);

        if (clues.size() >= session.getPlayerOrder().size()) {
            session.getStateData().put("step", "VOTING");
            session.setRoundStartedAtEpochMs(System.currentTimeMillis());
        }

        return session;
    }

    private GameSessionState handleCastVote(
            GameSessionState session,
            Long userId,
            String step,
            Map<String, Object> payload
    ) {
        if (!"VOTING".equals(step)) {
            throw new ApiException(HttpStatus.CONFLICT, "Henüz oylama aşamasına geçilmedi.");
        }

        Long targetUserId = asLong(payload != null ? payload.get("targetUserId") : null, null);
        if (targetUserId == null || !session.getPlayerOrder().contains(targetUserId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçerli bir oyuncu seçmelisiniz.");
        }
        if (targetUserId.equals(userId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kendinize oy veremezsiniz.");
        }

        Map<String, Long> votes = getVotesMap(session);
        String key = String.valueOf(userId);
        if (votes.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Oyunuzu zaten kullandınız.");
        }

        votes.put(key, targetUserId);
        session.getStateData().put("votes", votes);

        if (votes.size() >= session.getPlayerOrder().size()) {
            resolveVoting(session, votes);
        }

        return session;
    }

    private void resolveVoting(GameSessionState session, Map<String, Long> votes) {
        Long traitorUserId = asLong(session.getStateData().get("traitorUserId"), null);

        Map<Long, Integer> tally = new LinkedHashMap<>();
        for (Long pid : session.getPlayerOrder()) {
            tally.put(pid, 0);
        }
        for (Long votedTarget : votes.values()) {
            if (votedTarget != null) {
                tally.merge(votedTarget, 1, Integer::sum);
            }
        }

        int maxVotes = 0;
        List<Long> topSuspects = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : tally.entrySet()) {
            int count = entry.getValue();
            if (count > maxVotes) {
                maxVotes = count;
                topSuspects.clear();
                topSuspects.add(entry.getKey());
            } else if (count == maxVotes && count > 0) {
                topSuspects.add(entry.getKey());
            }
        }

        Long eliminatedUserId = topSuspects.size() == 1 ? topSuspects.get(0) : null;
        boolean traitorCaught = eliminatedUserId != null && eliminatedUserId.equals(traitorUserId);

        session.getStateData().put("step", "REVEAL");
        session.getStateData().put("eliminatedUserId", eliminatedUserId);
        session.getStateData().put("traitorCaught", traitorCaught);

        if (traitorCaught) {
            // Haini yakalayan köylülere puan ver; haine oy verenlere +120, diğer köylülere +100
            for (Long pid : session.getPlayerOrder()) {
                if (!Objects.equals(pid, traitorUserId)) {
                    Long votedFor = votes.get(String.valueOf(pid));
                    int bonus = Objects.equals(votedFor, traitorUserId) ? 120 : 100;
                    GameEngineSupport.addScore(session, pid, bonus);
                }
            }
            GameEngineSupport.finalizeByHighestScore(session);
        } else {
            // Hain kaçtı!
            if (traitorUserId != null) {
                GameEngineSupport.addScore(session, traitorUserId, 150);
            }
            session.setPhase("FINISHED");
            session.setTurnUserId(null);
            session.setWinnerUserId(traitorUserId);
            session.setDraw(false);
        }
    }

    @Override
    public Map<String, Object> toPublicView(GameSessionState session, Long viewerUserId) {
        boolean finished = "FINISHED".equals(session.getPhase());
        Long traitorUserId = asLong(session.getStateData().get("traitorUserId"), null);
        String secretLocation = GameEngineSupport.asString(session.getStateData().get("secretLocation"), "");
        String step = GameEngineSupport.asString(session.getStateData().get("step"), "CLUES");

        Map<String, String> clues = getCluesMap(session);
        Map<String, Long> votes = getVotesMap(session);

        String myRole = null;
        if (viewerUserId != null && session.getPlayerOrder().contains(viewerUserId)) {
            myRole = viewerUserId.equals(traitorUserId) ? "TRAITOR" : "VILLAGER";
        }

        List<Long> clueSubmittedUserIds = new ArrayList<>();
        for (String key : clues.keySet()) {
            Long parsed = asLong(key, null);
            if (parsed != null) {
                clueSubmittedUserIds.add(parsed);
            }
        }

        List<Long> votedUserIds = new ArrayList<>();
        for (String key : votes.keySet()) {
            Long parsed = asLong(key, null);
            if (parsed != null) {
                votedUserIds.add(parsed);
            }
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("step", finished ? "REVEAL" : step);
        view.put("myRole", myRole);
        view.put("locations", ISLAND_LOCATIONS);
        view.put("clues", clues);
        view.put("clueSubmittedUserIds", clueSubmittedUserIds);
        view.put("votedUserIds", votedUserIds);
        view.put("myVote", viewerUserId != null ? votes.get(String.valueOf(viewerUserId)) : null);

        if (finished) {
            Map<String, Integer> voteCounts = new LinkedHashMap<>();
            for (Long pid : session.getPlayerOrder()) {
                voteCounts.put(String.valueOf(pid), 0);
            }
            for (Long target : votes.values()) {
                if (target != null) {
                    voteCounts.merge(String.valueOf(target), 1, Integer::sum);
                }
            }

            view.put("secretLocation", secretLocation);
            view.put("traitorUserId", traitorUserId);
            view.put("eliminatedUserId", asLong(session.getStateData().get("eliminatedUserId"), null));
            view.put("traitorCaught", Boolean.TRUE.equals(session.getStateData().get("traitorCaught")));
            view.put("votes", votes);
            view.put("voteCounts", voteCounts);
        } else {
            // Güvenlik: oyun bitmeden gizli mekanı sadece köylüler görür; hain ve anonim yayın göremez
            view.put("secretLocation", "VILLAGER".equals(myRole) ? secretLocation : null);
            view.put("traitorUserId", null);
            view.put("eliminatedUserId", null);
            view.put("traitorCaught", null);
            view.put("votes", null);
            view.put("voteCounts", null);
        }

        return view;
    }

    private Map<String, String> getCluesMap(GameSessionState session) {
        Object raw = session.getStateData().get("clues");
        Map<String, String> result = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    result.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return result;
    }

    private Map<String, Long> getVotesMap(GameSessionState session) {
        Object raw = session.getStateData().get("votes");
        Map<String, Long> result = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    Long target = asLong(entry.getValue(), null);
                    if (target != null) {
                        result.put(String.valueOf(entry.getKey()), target);
                    }
                }
            }
        }
        return result;
    }

    private Long asLong(Object value, Long fallback) {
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
}
