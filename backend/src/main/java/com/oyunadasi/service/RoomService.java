package com.oyunadasi.service;

import com.oyunadasi.dto.RoomDtos.CreateRoomRequest;
import com.oyunadasi.dto.RoomDtos.LeaveRoomResponse;
import com.oyunadasi.dto.RoomDtos.RoomDto;
import com.oyunadasi.dto.RoomDtos.RoomPlayerDto;
import com.oyunadasi.dto.RoomEvent;
import com.oyunadasi.entity.GameMatch;
import com.oyunadasi.entity.GameType;
import com.oyunadasi.entity.MatchParticipant;
import com.oyunadasi.entity.User;
import com.oyunadasi.exception.ApiException;
import com.oyunadasi.game.MatchStartedEvent;
import com.oyunadasi.repository.GameMatchRepository;
import com.oyunadasi.repository.GameTypeRepository;
import com.oyunadasi.repository.MatchParticipantRepository;
import com.oyunadasi.room.RoomPlayerState;
import com.oyunadasi.room.RoomState;
import com.oyunadasi.room.RoomStore;
import com.oyunadasi.websocket.RoomEventPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RoomService {

    private static final String ROOM_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int ROOM_CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RoomStore roomStore;
    private final GameTypeRepository gameTypeRepository;
    private final GameMatchRepository gameMatchRepository;
    private final MatchParticipantRepository matchParticipantRepository;
    private final AuthService authService;
    private final RoomEventPublisher eventPublisher;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final AchievementService achievementService;
    private final ConcurrentHashMap<String, Object> roomLocks = new ConcurrentHashMap<>();

    public RoomService(
            RoomStore roomStore,
            GameTypeRepository gameTypeRepository,
            GameMatchRepository gameMatchRepository,
            MatchParticipantRepository matchParticipantRepository,
            AuthService authService,
            RoomEventPublisher eventPublisher,
            ApplicationEventPublisher applicationEventPublisher,
            AchievementService achievementService
    ) {
        this.roomStore = roomStore;
        this.gameTypeRepository = gameTypeRepository;
        this.gameMatchRepository = gameMatchRepository;
        this.matchParticipantRepository = matchParticipantRepository;
        this.authService = authService;
        this.eventPublisher = eventPublisher;
        this.applicationEventPublisher = applicationEventPublisher;
        this.achievementService = achievementService;
    }

    public RoomDto createRoom(Long userId, CreateRoomRequest request) {
        User host = authService.findUserOrThrow(userId);
        String gameCode = request.gameCode().trim().toUpperCase(Locale.ROOT);
        GameType gameType = gameTypeRepository.findByCode(gameCode)
                .filter(GameType::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Seçilen oyun bulunamadı."));

        String roomCode = generateUniqueCode();
        long nowMs = System.currentTimeMillis();

        RoomState state = new RoomState();
        state.setRoomCode(roomCode);
        state.setGameCode(gameType.getCode());
        state.setGameName(gameType.getName());
        state.setCategory(gameType.getCategory());
        state.setMinPlayers(gameType.getMinPlayers());
        state.setMaxPlayers(gameType.getMaxPlayers());
        state.setHostUserId(host.getId());
        state.setStatus("WAITING");
        state.setCreatedAtEpochMs(nowMs);
        state.getPlayers().add(new RoomPlayerState(
                host.getId(),
                host.getUsername(),
                host.getAvatarId(),
                host.isGuest(),
                true,
                true,
                nowMs
        ));

        roomStore.save(state);
        achievementService.unlockByCode(host, "SOCIAL_CAPTAIN");
        return toDto(state);
    }

    public RoomDto getRoom(String rawCode) {
        String code = normalizeCode(rawCode);
        RoomState state = getRoomOrThrow(code);
        return toDto(state);
    }

    public RoomDto joinRoom(Long userId, String rawCode) {
        String code = normalizeCode(rawCode);
        User user = authService.findUserOrThrow(userId);

        synchronized (lockFor(code)) {
            RoomState state = getRoomOrThrow(code);

            RoomPlayerState existing = findPlayer(state, user.getId());
            if (existing != null) {
                boolean wasDisconnected = !existing.isConnected();
                existing.setConnected(true);
                existing.setUsername(user.getUsername());
                existing.setAvatarId(user.getAvatarId());
                roomStore.save(state);
                RoomDto dto = toDto(state);
                if (wasDisconnected) {
                    eventPublisher.publish(code, RoomEvent.of(
                            "PLAYER_RECONNECTED",
                            code,
                            user.getId(),
                            user.getUsername(),
                            user.getUsername() + " yeniden bağlandı.",
                            dto
                    ));
                }
                return dto;
            }

            if (!"WAITING".equals(state.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "Bu odada oyun zaten başlamış.");
            }

            if (state.getPlayers().size() >= state.getMaxPlayers()) {
                throw new ApiException(HttpStatus.CONFLICT, "Oda dolu, yeni oyuncu katılamaz.");
            }

            state.getPlayers().add(new RoomPlayerState(
                    user.getId(),
                    user.getUsername(),
                    user.getAvatarId(),
                    user.isGuest(),
                    false,
                    true,
                    System.currentTimeMillis()
            ));

            roomStore.save(state);
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    "PLAYER_JOINED",
                    code,
                    user.getId(),
                    user.getUsername(),
                    user.getUsername() + " odaya katıldı.",
                    dto
            ));
            return dto;
        }
    }

    public RoomDto setReady(Long userId, String rawCode, boolean ready) {
        String code = normalizeCode(rawCode);
        synchronized (lockFor(code)) {
            RoomState state = getRoomOrThrow(code);
            if (!"WAITING".equals(state.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "Oyun başladıktan sonra hazır durumu değiştirilemez.");
            }

            RoomPlayerState player = findPlayer(state, userId);
            if (player == null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Bu odanın üyesi değilsiniz.");
            }

            player.setReady(ready);
            roomStore.save(state);
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    "PLAYER_READY_CHANGED",
                    code,
                    player.getUserId(),
                    player.getUsername(),
                    player.getUsername() + (ready ? " hazır." : " hazır değil."),
                    dto
            ));
            return dto;
        }
    }

    public LeaveRoomResponse leaveRoom(Long userId, String rawCode) {
        String code = normalizeCode(rawCode);
        synchronized (lockFor(code)) {
            RoomState state = getRoomOrThrow(code);
            RoomPlayerState departing = findPlayer(state, userId);
            if (departing == null) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Bu odada bulunmuyorsunuz.");
            }
            state.getPlayers().removeIf(p -> p.getUserId().equals(userId));

            if (state.getPlayers().isEmpty()) {
                roomStore.delete(code);
                roomLocks.remove(code);
                return new LeaveRoomResponse(code, true, null);
            }

            if (userId.equals(state.getHostUserId())) {
                RoomPlayerState nextHost = state.getPlayers().get(0);
                state.setHostUserId(nextHost.getUserId());
                nextHost.setReady(true);
            }

            roomStore.save(state);
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    "PLAYER_LEFT",
                    code,
                    departing.getUserId(),
                    departing.getUsername(),
                    departing.getUsername() + " odadan ayrıldı.",
                    dto
            ));
            return new LeaveRoomResponse(code, false, dto);
        }
    }

    @Transactional
    public RoomDto startGame(Long userId, String rawCode) {
        String code = normalizeCode(rawCode);
        synchronized (lockFor(code)) {
            RoomState state = getRoomOrThrow(code);

            if (!userId.equals(state.getHostUserId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Oyunu yalnızca oda sahibi başlatabilir.");
            }
            if (!"WAITING".equals(state.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "Oyun zaten başlatılmış.");
            }
            if (state.getPlayers().size() < state.getMinPlayers()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Oyunu başlatmak için en az " + state.getMinPlayers() + " oyuncu gerekli."
                );
            }

            boolean allReady = state.getPlayers().stream()
                    .allMatch(p -> p.getUserId().equals(state.getHostUserId()) || p.isReady());
            if (!allReady) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Tüm oyuncular hazır olmadan oyun başlatılamaz.");
            }

            GameType gameType = gameTypeRepository.findByCode(state.getGameCode())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Oyun türü bulunamadı."));
            User host = authService.findUserOrThrow(state.getHostUserId());

            GameMatch match = new GameMatch();
            match.setRoomCode(state.getRoomCode());
            match.setGameType(gameType);
            match.setHostUser(host);
            match.setStatus("IN_PROGRESS");
            match.setStartedAt(OffsetDateTime.now());
            GameMatch savedMatch = gameMatchRepository.save(match);

            for (RoomPlayerState playerState : state.getPlayers()) {
                User participantUser = authService.findUserOrThrow(playerState.getUserId());
                MatchParticipant participant = new MatchParticipant();
                participant.setMatch(savedMatch);
                participant.setUser(participantUser);
                matchParticipantRepository.save(participant);
            }

            state.setStatus("IN_GAME");
            state.setMatchId(savedMatch.getId());
            roomStore.save(state);
            applicationEventPublisher.publishEvent(new MatchStartedEvent(state, savedMatch.getId()));
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    "GAME_STARTED",
                    code,
                    host.getId(),
                    host.getUsername(),
                    "Oyun başladı!",
                    dto
            ));
            return dto;
        }
    }

    @Transactional
    public RoomDto rematch(Long userId, String rawCode) {
        String code = normalizeCode(rawCode);
        synchronized (lockFor(code)) {
            RoomState state = getRoomOrThrow(code);
            if (!userId.equals(state.getHostUserId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Rövanş maçını yalnızca oda sahibi başlatabilir.");
            }
            if (state.getPlayers().size() < state.getMinPlayers()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Rövanş için yeterli oyuncu yok.");
            }

            GameType gameType = gameTypeRepository.findByCode(state.getGameCode())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Oyun türü bulunamadı."));
            User host = authService.findUserOrThrow(state.getHostUserId());

            GameMatch match = new GameMatch();
            match.setRoomCode(state.getRoomCode());
            match.setGameType(gameType);
            match.setHostUser(host);
            match.setStatus("IN_PROGRESS");
            match.setStartedAt(OffsetDateTime.now());
            GameMatch savedMatch = gameMatchRepository.save(match);

            for (RoomPlayerState playerState : state.getPlayers()) {
                User participantUser = authService.findUserOrThrow(playerState.getUserId());
                MatchParticipant participant = new MatchParticipant();
                participant.setMatch(savedMatch);
                participant.setUser(participantUser);
                matchParticipantRepository.save(participant);
            }

            state.setStatus("IN_GAME");
            state.setMatchId(savedMatch.getId());
            roomStore.save(state);
            applicationEventPublisher.publishEvent(new MatchStartedEvent(state, savedMatch.getId()));
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    "GAME_REMATCH",
                    code,
                    host.getId(),
                    host.getUsername(),
                    "Yeni rövanş oyunu başladı!",
                    dto
            ));
            return dto;
        }
    }

    public RoomDto markPlayerConnection(Long userId, String rawCode, boolean connected) {
        String code = normalizeCode(rawCode);
        synchronized (lockFor(code)) {
            RoomState state = roomStore.findByCode(code).orElse(null);
            if (state == null) {
                return null;
            }
            RoomPlayerState player = findPlayer(state, userId);
            if (player == null || player.isConnected() == connected) {
                return toDto(state);
            }

            player.setConnected(connected);
            roomStore.save(state);
            RoomDto dto = toDto(state);
            eventPublisher.publish(code, RoomEvent.of(
                    connected ? "PLAYER_RECONNECTED" : "PLAYER_DISCONNECTED",
                    code,
                    player.getUserId(),
                    player.getUsername(),
                    player.getUsername() + (connected ? " yeniden bağlandı." : " bağlantısı kesildi."),
                    dto
            ));
            return dto;
        }
    }

    public void sendLobbyChat(Long userId, String rawCode, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        String cleanText = text.trim();
        if (cleanText.length() > 240) {
            cleanText = cleanText.substring(0, 240);
        }
        String code = normalizeCode(rawCode);
        RoomState state = getRoomOrThrow(code);
        RoomPlayerState player = findPlayer(state, userId);
        if (player == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bu odanın üyesi değilsiniz.");
        }

        eventPublisher.publish(code, RoomEvent.withPayload(
                "LOBBY_CHAT",
                code,
                player.getUserId(),
                player.getUsername(),
                cleanText,
                null,
                Map.of(
                        "avatarId", player.getAvatarId(),
                        "text", cleanText
                )
        ));
    }

    private RoomState getRoomOrThrow(String code) {
        return roomStore.findByCode(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Oyun odası bulunamadı: " + code));
    }

    private RoomPlayerState findPlayer(RoomState state, Long userId) {
        return state.getPlayers().stream()
                .filter(p -> p.getUserId().equals(userId))
                .findFirst()
                .orElse(null);
    }

    private Object lockFor(String code) {
        return roomLocks.computeIfAbsent(code, k -> new Object());
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Oda kodu boş olamaz.");
        }
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 15; attempt++) {
            StringBuilder sb = new StringBuilder(ROOM_CODE_LENGTH);
            for (int i = 0; i < ROOM_CODE_LENGTH; i++) {
                sb.append(ROOM_ALPHABET.charAt(RANDOM.nextInt(ROOM_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!roomStore.exists(candidate)) {
                return candidate;
            }
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Benzersiz oda kodu üretilemedi.");
    }

    private RoomDto toDto(RoomState state) {
        List<RoomPlayerDto> players = state.getPlayers().stream()
                .map(p -> new RoomPlayerDto(
                        p.getUserId(),
                        p.getUsername(),
                        p.getAvatarId(),
                        p.isGuest(),
                        p.isReady(),
                        p.isConnected(),
                        p.getUserId().equals(state.getHostUserId())
                ))
                .toList();

        return new RoomDto(
                state.getRoomCode(),
                state.getGameCode(),
                state.getGameName(),
                state.getCategory(),
                state.getMinPlayers(),
                state.getMaxPlayers(),
                state.getHostUserId(),
                state.getStatus(),
                state.getMatchId(),
                "/oda?code=" + state.getRoomCode(),
                players,
                Instant.ofEpochMilli(state.getCreatedAtEpochMs())
        );
    }
}
