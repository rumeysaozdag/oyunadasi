package com.oyunadasi.game;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyunadasi.entity.QuizQuestion;
import com.oyunadasi.exception.ApiException;
import com.oyunadasi.repository.QuizQuestionRepository;
import com.oyunadasi.room.RoomState;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class QuizArenaEngine implements GameEngine {

    private static final int ROUND_SECONDS = 15;
    private static final int TOTAL_ROUNDS = 5;

    private record QuestionItem(
            String category,
            String questionText,
            List<String> options,
            int correctOptionIndex
    ) {}

    private static final List<QuestionItem> BUILTIN_QUESTIONS = List.of(
            new QuestionItem("Genel Kültür", "Türkiye'nin yüzölçümü bakımından en büyük ili hangisidir?",
                    List.of("Ankara", "Konya", "Sivas", "Erzurum"), 1),
            new QuestionItem("Bilim & Teknoloji", "HTTP protokolünde '404' durum kodu ne anlama gelir?",
                    List.of("Sunucu Hatası", "Yetkisiz Erişim", "Bulunamadı", "Başarılı"), 2),
            new QuestionItem("Coğrafya", "Dünyanın en büyük okyanusu hangisidir?",
                    List.of("Atlas Okyanusu", "Hint Okyanusu", "Pasifik Okyanusu", "Arktik Okyanusu"), 2),
            new QuestionItem("Sanat & Kültür", "Mona Lisa tablosunun ressamı kimdir?",
                    List.of("Pablo Picasso", "Leonardo da Vinci", "Vincent van Gogh", "Salvador Dali"), 1),
            new QuestionItem("Bilim & Teknoloji", "Güneş sistemindeki en büyük gezegen hangisidir?",
                    List.of("Mars", "Venüs", "Jüpiter", "Satürn"), 2),
            new QuestionItem("Spor", "Bir basketbol takımında sahada aynı anda kaç oyuncu bulunur?",
                    List.of("5", "6", "7", "11"), 0)
    );

    private final QuizQuestionRepository quizQuestionRepository;
    private final ObjectMapper objectMapper;

    public QuizArenaEngine(QuizQuestionRepository quizQuestionRepository, ObjectMapper objectMapper) {
        this.quizQuestionRepository = quizQuestionRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public String gameCode() {
        return "QUIZ_ARENA";
    }

    @Override
    public GameSessionState initSession(RoomState room, Long matchId) {
        List<QuestionItem> pool = loadQuestionPool();
        Collections.shuffle(pool);
        int rounds = Math.min(TOTAL_ROUNDS, pool.size());
        List<Map<String, Object>> selectedQuestions = pool.subList(0, rounds).stream()
                .map(q -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("category", q.category());
                    m.put("questionText", q.questionText());
                    m.put("options", q.options());
                    m.put("correctOptionIndex", q.correctOptionIndex());
                    return m;
                })
                .toList();

        GameSessionState session = GameEngineSupport.baseSession(room, matchId, rounds, ROUND_SECONDS);
        session.setTurnUserId(null); // Herkes eş zamanlı yanıtlar
        session.getStateData().put("questions", new ArrayList<>(selectedQuestions));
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
            throw new ApiException(HttpStatus.CONFLICT, "Bilgi Arenası sona erdi.");
        }

        if ("NEXT_ROUND".equalsIgnoreCase(actionType)) {
            if ("ROUND_END".equals(session.getPhase()) || isRoundExpired(session)) {
                return advanceRound(session);
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mevcut soru henüz tamamlanmadı.");
        }

        if (!"SUBMIT_ANSWER".equalsIgnoreCase(actionType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz bilgi yarışması işlemi.");
        }

        if (!"ACTIVE".equals(session.getPhase())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu tur için cevap süresi kapandı.");
        }

        int optionIndex = GameEngineSupport.asInt(payload != null ? payload.get("optionIndex") : null, -1);
        if (optionIndex < 0 || optionIndex > 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçersiz şık seçimi.");
        }

        @SuppressWarnings("unchecked")
        Map<String, Integer> answers = (Map<String, Integer>) session.getStateData().get("answers");
        String key = String.valueOf(userId);
        if (answers.containsKey(key)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu soruyu zaten yanıtladınız.");
        }

        answers.put(key, optionIndex);

        Map<String, Object> currentQ = currentQuestion(session);
        int correctIndex = GameEngineSupport.asInt(currentQ.get("correctOptionIndex"), 0);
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
        Map<String, Object> q = currentQuestion(session);
        @SuppressWarnings("unchecked")
        Map<String, Integer> answers = (Map<String, Integer>) session.getStateData().get("answers");

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("category", q.get("category"));
        view.put("questionText", q.get("questionText"));
        view.put("options", q.get("options"));
        view.put("answeredUserIds", answers.keySet().stream().map(Long::valueOf).toList());
        view.put("myAnswer", answers.get(String.valueOf(viewerUserId)));
        // Doğru cevabı yalnızca tur bittiğinde veya oyun sona erdiğinde aç
        if (!"ACTIVE".equals(session.getPhase())) {
            view.put("correctOptionIndex", q.get("correctOptionIndex"));
        } else {
            view.put("correctOptionIndex", null);
        }
        return view;
    }

    private GameSessionState advanceRound(GameSessionState session) {
        if (session.getRound() >= session.getMaxRounds()) {
            Map<String, Object> q = currentQuestion(session);
            session.getStateData().put("lastRoundCorrectIndex", q.get("correctOptionIndex"));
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
    private Map<String, Object> currentQuestion(GameSessionState session) {
        List<Map<String, Object>> questions = (List<Map<String, Object>>) session.getStateData().get("questions");
        int idx = Math.max(0, Math.min(session.getRound() - 1, questions.size() - 1));
        return questions.get(idx);
    }

    private List<QuestionItem> loadQuestionPool() {
        List<QuizQuestion> dbQuestions = quizQuestionRepository.findAll();
        List<QuestionItem> items = new ArrayList<>();
        for (QuizQuestion q : dbQuestions) {
            try {
                List<String> opts = objectMapper.readValue(q.getOptionsJson(), new TypeReference<>() {});
                if (opts.size() >= 2) {
                    items.add(new QuestionItem(q.getCategory(), q.getQuestionText(), opts, q.getCorrectOptionIndex()));
                }
            } catch (Exception ignored) {
                // Bozuk kayıt varsa atla
            }
        }
        if (items.size() < TOTAL_ROUNDS) {
            items = new ArrayList<>(BUILTIN_QUESTIONS);
        }
        return items;
    }
}
