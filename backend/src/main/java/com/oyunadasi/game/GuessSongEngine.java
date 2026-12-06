package com.oyunadasi.game;

import com.oyunadasi.exception.ApiException;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class GuessSongEngine implements GameEngine {

    private static final int TOTAL_ROUNDS = 5;
    private static final int ROUND_SECONDS = 15;

    private record SongQuestion(
            String artistHint,
            String era,
            String clueText,
            List<String> options,
            int correctOptionIndex,
            List<Integer> melodyNotes
    ) {}

    private static final List<SongQuestion> SONG_BANK = List.of(
            new SongQuestion(
                    "Popun Megastarı",
                    "1990'lar",
                    "'Yakalarsam mucuk mucuk' nakaratıyla dünyaca ünlenen 90'lar Türkçe pop klasiği hangisidir?",
                    List.of("Kuzu Kuzu", "Şımarık", "Dudu", "Ölürüm Sana"),
                    1,
                    List.of(330, 392, 440, 392, 330, 294, 330)
            ),
            new SongQuestion(
                    "Anadolu Rock Efsanesi",
                    "1970'ler",
                    "'Yar elinden tutamadım, ağlar ağlar' sözleriyle hafızalara kazınan Anadolu rock başyapıtı hangisidir?",
                    List.of("Dağlar Dağlar", "Gülpembe", "Sarı Çizmeli Mehmet Ağa", "Dönence"),
                    0,
                    List.of(294, 330, 349, 392, 349, 330, 294)
            ),
            new SongQuestion(
                    "Minik Serçe",
                    "1990'lar",
                    "'Gülümse hadi gülümse, bulutlar gitsin' dizeleriyle umut veren efsane parça hangisidir?",
                    List.of("Firuze", "Tükeneceğiz", "Gülümse", "Vazgeçtim"),
                    2,
                    List.of(262, 330, 392, 440, 392, 330, 262)
            ),
            new SongQuestion(
                    "Türkçe Rock Grubu",
                    "2000'ler",
                    "'Kimseyi görmedim ben senden daha güzel' nakaratıyla konserlerin vazgeçilmezi olan şarkı hangisidir?",
                    List.of("Bu Akşam", "Her Şeyi Yak", "Elleri Ellerime", "Senden Daha Güzel"),
                    3,
                    List.of(330, 330, 392, 440, 494, 440, 392)
            ),
            new SongQuestion(
                    "Eurovision Şampiyonu",
                    "2000'ler",
                    "2003 yılında Türkiye'ye ilk Eurovision birinciliğini getiren unutulmaz şarkı hangisidir?",
                    List.of("Everyway That I Can", "Dinle", "Düm Tek Tek", "For Real"),
                    0,
                    List.of(392, 440, 494, 523, 494, 440, 392)
            ),
            new SongQuestion(
                    "Anadolu Rock Ustası",
                    "1970'ler",
                    "'İşçisin sen işçi kal, giy dedi tulumları' sözleriyle bilinen hikâye şarkısı hangisidir?",
                    List.of("Resimdeki Gözyaşları", "Ceviz Ağacı", "Tamirci Çırağı", "Namus Belası"),
                    2,
                    List.of(262, 294, 330, 349, 330, 294, 262)
            ),
            new SongQuestion(
                    "Alternatif Rock & Rap Grubu",
                    "2010'lar",
                    "2010 Eurovision'da Türkiye'ye ikincilik kazandıran enerjik rock şarkısı hangisidir?",
                    List.of("Bir Kadın Çizeceksin", "We Could Be the Same", "Dursun Zaman", "Cevapsız Sorular"),
                    1,
                    List.of(349, 392, 440, 523, 494, 440, 392)
            ),
            new SongQuestion(
                    "Türkçe Rock Solisti",
                    "2000'ler",
                    "'Bugün benim doğum günüm, hem sarhoşum hem yastayım' sözleriyle başlayan kült parça hangisidir?",
                    List.of("İstanbul'da Sonbahar", "Papatya", "Gemiler", "Paramparça"),
                    3,
                    List.of(440, 392, 349, 330, 294, 330, 392)
            ),
            new SongQuestion(
                    "Modern Pop & Alternatif",
                    "2010'lar",
                    "'Öyle kolaysa gel başımdan kalkma' sözleriyle milyonlarca kez dinlenen şarkı hangisidir?",
                    List.of("Öyle Kolaysa", "Gel", "Sarmaşık", "Antidepresan"),
                    0,
                    List.of(294, 349, 440, 494, 440, 392, 349)
            ),
            new SongQuestion(
                    "Süperstar",
                    "2010'lar",
                    "'Yakar geçerim, yıkar geçerim' nakaratıyla Süperstar'ın 2011 yazına damga vuran hiti hangisidir?",
                    List.of("Uykusuz Her Gece", "Bambaşka Biri", "Yakar Geçerim", "Yaz Yaz Yaz"),
                    2,
                    List.of(392, 523, 494, 440, 392, 440, 523)
            )
    );

    @Override
    public String gameCode() {
        return "GUESS_SONG";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<SongQuestion> pool = new ArrayList<>(SONG_BANK);
        Collections.shuffle(pool);
        int rounds = Math.min(TOTAL_ROUNDS, pool.size());

        List<Map<String, Object>> selectedSongs = new ArrayList<>(rounds);
        for (int i = 0; i < rounds; i++) {
            SongQuestion q = pool.get(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("artistHint", q.artistHint());
            entry.put("era", q.era());
            entry.put("clueText", q.clueText());
            entry.put("options", new ArrayList<>(q.options()));
            entry.put("correctOptionIndex", q.correctOptionIndex());
            entry.put("melodyNotes", new ArrayList<>(q.melodyNotes()));
            selectedSongs.add(entry);
        }

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, rounds, ROUND_SECONDS);
        session.setTurnUserId(null); // Herkes eş zamanlı yanıtlar
        session.getStateData().put("songs", selectedSongs);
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
            throw new ApiException(HttpStatus.CONFLICT, "Şarkıyı Bil oyunu sona erdi.");
        }

        if (!session.getPlayerOrder().contains(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu odadaki aktif oyunculardan değilsiniz.");
        }

        String action = actionType != null ? actionType.trim().toUpperCase(Locale.ROOT) : "";

        if ("NEXT_ROUND".equals(action)) {
            if ("ROUND_END".equals(session.getPhase()) || isRoundExpired(session)) {
                return advanceRound(session);
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mevcut şarkı turu henüz tamamlanmadı.");
        }

        if (!"SUBMIT_ANSWER".equals(action)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz şarkı tahmin işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu tur için cevap süresi kapandı.");
        }

        int optionIndex = GameEngineSupport.asInt(payload != null ? payload.get("optionIndex") : null, -1);
        if (optionIndex < 0 || optionIndex > 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz şık seçimi.");
        }

        Map<String, Integer> answers = getAnswersMap(session);
        String key = String.valueOf(userId);
        if (answers.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu şarkı için zaten cevap verdiniz.");
        }

        answers.put(key, optionIndex);
        session.getStateData().put("answers", answers);

        Map<String, Object> currentSong = currentSong(session);
        int correctIndex = GameEngineSupport.asInt(currentSong.get("correctOptionIndex"), 0);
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
        Map<String, Object> song = currentSong(session);
        Map<String, Integer> answers = getAnswersMap(session);

        List<Long> answeredUserIds = new ArrayList<>();
        for (String key : answers.keySet()) {
            try {
                answeredUserIds.add(Long.valueOf(key));
            } catch (NumberFormatException ignored) {
                // Geçersiz anahtar varsa atla
            }
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("artistHint", GameEngineSupport.asString(song.get("artistHint"), "Sanatçı"));
        view.put("era", GameEngineSupport.asString(song.get("era"), ""));
        view.put("clueText", GameEngineSupport.asString(song.get("clueText"), ""));
        view.put("options", GameEngineSupport.asStringList(song.get("options")));
        view.put("melodyNotes", GameEngineSupport.asIntList(song.get("melodyNotes")));
        view.put("answeredUserIds", answeredUserIds);
        view.put("myAnswer", viewerUserId != null ? answers.get(String.valueOf(viewerUserId)) : null);

        // Hile önleme: doğru cevap yalnızca tur bittiğinde veya oyun sona erdiğinde açılır
        if (!"ACTIVE".equals(session.getPhase())) {
            view.put("correctOptionIndex", GameEngineSupport.asInt(song.get("correctOptionIndex"), 0));
        } else {
            view.put("correctOptionIndex", null);
        }
        return view;
    }

    private GameSessionState advanceRound(GameSessionState session) {
        if (session.getRound() >= session.getMaxRounds()) {
            Map<String, Object> song = currentSong(session);
            session.getStateData().put("lastRoundCorrectIndex", GameEngineSupport.asInt(song.get("correctOptionIndex"), 0));
            GameEngineSupport.finalizeByHighestScore(session);
            return session;
        }
        session.setRound(session.getRound() + 1);
        session.setPhase("ACTIVE");
        session.setTurnUserId(null);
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
    private Map<String, Object> currentSong(GameSessionState session) {
        List<Map<String, Object>> songs = (List<Map<String, Object>>) session.getStateData().get("songs");
        int idx = Math.max(0, Math.min(session.getRound() - 1, songs.size() - 1));
        return songs.get(idx);
    }

    private Map<String, Integer> getAnswersMap(GameSessionState session) {
        Object raw = session.getStateData().get("answers");
        Map<String, Integer> result = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(String.valueOf(entry.getKey()), GameEngineSupport.asInt(entry.getValue(), -1));
                }
            }
        }
        return result;
    }
}
