package com.oyunadasi.service;

import com.oyunadasi.dto.SocialDtos.LeaderboardEntryDto;
import com.oyunadasi.dto.SocialDtos.MatchHistoryItemDto;
import com.oyunadasi.entity.MatchParticipant;
import com.oyunadasi.entity.User;
import com.oyunadasi.repository.MatchParticipantRepository;
import com.oyunadasi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardService {

    private final UserRepository userRepository;
    private final MatchParticipantRepository participantRepository;

    public LeaderboardService(
            UserRepository userRepository,
            MatchParticipantRepository participantRepository
    ) {
        this.userRepository = userRepository;
        this.participantRepository = participantRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getLeaderboard(String period, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));

        if ("weekly".equalsIgnoreCase(period)) {
            return buildWeeklyLeaderboard(safeLimit);
        }

        List<User> topUsers = userRepository.findTop50ByGamesPlayedGreaterThanOrderByTotalScoreDescGamesWonDesc(0);
        List<LeaderboardEntryDto> result = new ArrayList<>();
        int max = Math.min(safeLimit, topUsers.size());
        for (int i = 0; i < max; i++) {
            User u = topUsers.get(i);
            int winRate = computeWinRate(u.getGamesWon(), u.getGamesPlayed());
            result.add(new LeaderboardEntryDto(
                    i + 1,
                    u.getId(),
                    u.getUsername(),
                    u.getAvatarId(),
                    u.getTotalScore(),
                    u.getGamesPlayed(),
                    u.getGamesWon(),
                    winRate
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<MatchHistoryItemDto> getMatchHistory(Long userId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return participantRepository.findFinishedHistoryByUserId(userId).stream()
                .limit(safeLimit)
                .map(mp -> new MatchHistoryItemDto(
                        mp.getMatch().getId(),
                        mp.getMatch().getRoomCode(),
                        mp.getMatch().getGameType().getCode(),
                        mp.getMatch().getGameType().getName(),
                        mp.getScore(),
                        mp.getPlacement(),
                        mp.isWinner(),
                        mp.getMatch().getEndedAt() != null
                                ? mp.getMatch().getEndedAt()
                                : mp.getJoinedAt()
                ))
                .toList();
    }

    private List<LeaderboardEntryDto> buildWeeklyLeaderboard(int limit) {
        OffsetDateTime since = OffsetDateTime.now().minusDays(7);
        List<MatchParticipant> rows = participantRepository.findFinishedSince(since);

        Map<Long, WeeklyAggregate> grouped = new LinkedHashMap<>();
        for (MatchParticipant mp : rows) {
            User user = mp.getUser();
            WeeklyAggregate agg = grouped.computeIfAbsent(user.getId(), id -> new WeeklyAggregate(user));
            agg.totalScore += Math.max(0, mp.getScore());
            agg.gamesPlayed += 1;
            if (mp.isWinner()) {
                agg.gamesWon += 1;
            }
        }

        List<WeeklyAggregate> sorted = grouped.values().stream()
                .sorted(Comparator
                        .comparingInt((WeeklyAggregate a) -> a.totalScore).reversed()
                        .thenComparing(Comparator.comparingInt((WeeklyAggregate a) -> a.gamesWon).reversed()))
                .limit(limit)
                .toList();

        List<LeaderboardEntryDto> result = new ArrayList<>(sorted.size());
        for (int i = 0; i < sorted.size(); i++) {
            WeeklyAggregate a = sorted.get(i);
            result.add(new LeaderboardEntryDto(
                    i + 1,
                    a.user.getId(),
                    a.user.getUsername(),
                    a.user.getAvatarId(),
                    a.totalScore,
                    a.gamesPlayed,
                    a.gamesWon,
                    computeWinRate(a.gamesWon, a.gamesPlayed)
            ));
        }
        return result;
    }

    private int computeWinRate(int won, int played) {
        if (played <= 0) {
            return 0;
        }
        return (int) Math.round((won * 100.0) / played);
    }

    private static final class WeeklyAggregate {
        final User user;
        int totalScore;
        int gamesPlayed;
        int gamesWon;

        WeeklyAggregate(User user) {
            this.user = user;
        }
    }
}
