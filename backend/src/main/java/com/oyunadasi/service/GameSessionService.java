package com.oyunadasi.service;

import com.oyunadasi.dto.GameDtos.GameSessionViewDto;
import com.oyunadasi.dto.RoomEvent;
import com.oyunadasi.entity.GameMatch;
import com.oyunadasi.entity.MatchParticipant;
import com.oyunadasi.entity.User;
import com.oyunadasi.exception.ApiException;
import com.oyunadasi.game.GameEngine;
import com.oyunadasi.game.GameSessionState;
import com.oyunadasi.game.GameSessionStore;
import com.oyunadasi.game.MatchStartedEvent;
import com.oyunadasi.repository.GameMatchRepository;
import com.oyunadasi.repository.MatchParticipantRepository;
import com.oyunadasi.repository.UserRepository;
import com.oyunadasi.room.RoomPlayerState;
import com.oyunadasi.room.RoomState;
import com.oyunadasi.room.RoomStore;
import com.oyunadasi.websocket.RoomEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GameSessionService {

    private final Map<String, GameEngine> engines;
    private final GameSessionStore sessionStore;
    private final RoomStore roomStore;
    private final GameMatchRepository gameMatchRepository;
    private final MatchParticipantRepository participantRepository;
    private final UserRepository userRepository;
    private final RoomEventPublisher eventPublisher;
    private final AchievementService achievementService;
    private final ConcurrentHashMap<String, Object> sessionLocks = new ConcurrentHashMap<>();

    public GameSessionService(
            List<GameEngine> engineList,
            GameSessionStore sessionStore,
            RoomStore roomStore,
            GameMatchRepository gameMatchRepository,
            MatchParticipantRepository participantRepository,
            UserRepository userRepository,
            RoomEventPublisher eventPublisher,
            AchievementService achievementService
    ) {
        this.engines = engineList.stream()
                .collect(Collectors.toMap(GameEngine::gameCode, Function.identity()));
        this.sessionStore = sessionStore;
        this.roomStore = roomStore;
        this.gameMatchRepository = gameMatchRepository;
        this.participantRepository = participantRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.achievementService = achievementService;
    }

    @EventListener
    public void onMatchStarted(MatchStartedEvent event) {
        startSession(event.roomState(), event.matchId());
    }

    public GameSessionViewDto startSession(RoomState room, Long matchId) {
        GameEngine engine = getEngineOrThrow(room.getGameCode());
        GameSessionState session = engine.initSession(room, matchId);
        sessionStore.save(session);
        broadcastState(session, engine, "GAME_STATE_UPDATED", null, "Oyun başladı!");
        return toView(session, engine, room.getHostUserId());
    }

    public GameSessionViewDto getSessionView(String rawCode, Long viewerUserId) {
        String code = normalizeCode(rawCode);
        RoomState room = requireRoomMembership(code, viewerUserId);
        GameSessionState session = sessionStore.findByRoomCode(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Aktif oyun oturumu bulunamadı."));
        GameEngine engine = getEngineOrThrow(room.getGameCode());
        return toView(session, engine, viewerUserId);
    }

    @Transactional
    public GameSessionViewDto submitAction(
            String rawCode,
            Long userId,
            String actionType,
            Map<String, Object> payload
    ) {
        String code = normalizeCode(rawCode);
        synchronized (sessionLocks.computeIfAbsent(code, k -> new Object())) {
            RoomState room = requireRoomMembership(code, userId);
            GameSessionState session = sessionStore.findByRoomCode(code)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Aktif oyun oturumu bulunamadı."));

            GameEngine engine = getEngineOrThrow(session.getGameCode());
            GameSessionState updated = engine.handleAction(session, userId, actionType, payload);

            boolean justFinished = "FINISHED".equals(updated.getPhase()) && !updated.isStatsPersisted();
            if (justFinished) {
                persistMatchCompletion(updated, room);
                updated.setStatsPersisted(true);
            }

            sessionStore.save(updated);

            String actorName = room.getPlayers().stream()
                    .filter(p -> p.getUserId().equals(userId))
                    .map(RoomPlayerState::getUsername)
                    .findFirst()
                    .orElse(null);

            String eventType = justFinished ? "GAME_FINISHED" : "GAME_STATE_UPDATED";
            String msg = justFinished ? "Oyun tamamlandı!" : null;
            broadcastState(updated, engine, eventType, actorName, msg);

            return toView(updated, engine, userId);
        }
    }

    private void persistMatchCompletion(GameSessionState session, RoomState room) {
        if (session.getMatchId() == null) {
            return;
        }
        GameMatch match = gameMatchRepository.findById(session.getMatchId()).orElse(null);
        if (match != null) {
            match.setStatus("FINISHED");
            match.setEndedAt(OffsetDateTime.now());
            gameMatchRepository.save(match);
        }

        List<Map.Entry<Long, Integer>> sorted = session.getScores().entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .toList();
        Map<Long, Integer> placements = new HashMap<>();
        for (int i = 0; i < sorted.size(); i++) {
            placements.put(sorted.get(i).getKey(), i + 1);
        }

        List<MatchParticipant> participants = participantRepository.findByMatchId(session.getMatchId());
        for (MatchParticipant participant : participants) {
            Long uid = participant.getUser().getId();
            int score = session.getScores().getOrDefault(uid, 0);
            boolean isWinner = !session.isDraw() && uid.equals(session.getWinnerUserId());
            participant.setScore(score);
            participant.setPlacement(placements.getOrDefault(uid, 1));
            participant.setWinner(isWinner);
            participantRepository.save(participant);

            User user = participant.getUser();
            user.setGamesPlayed(user.getGamesPlayed() + 1);
            user.setTotalScore(user.getTotalScore() + Math.max(0, score));
            if (isWinner) {
                user.setGamesWon(user.getGamesWon() + 1);
            }
            User savedUser = userRepository.save(user);
            achievementService.evaluateAfterMatch(savedUser, session.getGameCode(), score, isWinner);
        }

        room.setStatus("FINISHED");
        roomStore.save(room);
    }

    private void broadcastState(
            GameSessionState session,
            GameEngine engine,
            String eventType,
            String actorUsername,
            String message
    ) {
        // Genel oda kanalına anonim (viewerUserId = null) maskeli durum yayınla
        GameSessionViewDto publicView = toView(session, engine, null);
        eventPublisher.publish(
                session.getRoomCode(),
                RoomEvent.withPayload(
                        eventType,
                        session.getRoomCode(),
                        null,
                        actorUsername,
                        message,
                        null,
                        publicView
                )
        );

        // Her oyuncuya kendi gizli bilgilerini (örn. Çiz ve Tahmin Et gizli kelimesi) içeren özel görünümü gönder
        for (Long playerId : session.getPlayerOrder()) {
            GameSessionViewDto privateView = toView(session, engine, playerId);
            eventPublisher.publishPrivateGameView(playerId, session.getRoomCode(), privateView);
        }
    }

    private RoomState requireRoomMembership(String code, Long userId) {
        RoomState room = roomStore.findByCode(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Oda bulunamadı: " + code));
        boolean member = room.getPlayers().stream().anyMatch(p -> p.getUserId().equals(userId));
        if (!member) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu odanın üyesi değilsiniz.");
        }
        return room;
    }

    private GameEngine getEngineOrThrow(String gameCode) {
        GameEngine engine = engines.get(gameCode);
        if (engine == null) {
            throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "Bu oyun için motor bulunamadı: " + gameCode);
        }
        return engine;
    }

    private GameSessionViewDto toView(GameSessionState session, GameEngine engine, Long viewerUserId) {
        return new GameSessionViewDto(
                session.getRoomCode(),
                session.getGameCode(),
                session.getMatchId(),
                session.getPhase(),
                session.getRound(),
                session.getMaxRounds(),
                session.getTurnUserId(),
                session.getWinnerUserId(),
                session.isDraw(),
                session.getRoundStartedAtEpochMs(),
                session.getRoundDurationSeconds(),
                session.getPlayerOrder(),
                session.getScores(),
                engine.toPublicView(session, viewerUserId)
        );
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Oda kodu boş olamaz.");
        }
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }
}
