package com.oyunadasi.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;
import java.util.List;

public final class SocialDtos {

    private SocialDtos() {}

    public record LeaderboardEntryDto(
            int rank,
            Long userId,
            String username,
            String avatarId,
            int totalScore,
            int gamesPlayed,
            int gamesWon,
            int winRate
    ) {}

    public record AchievementItemDto(
            String code,
            String name,
            String description,
            String icon,
            int pointsReward,
            boolean unlocked,
            OffsetDateTime unlockedAt
    ) {}

    public record MatchHistoryItemDto(
            Long matchId,
            String roomCode,
            String gameCode,
            String gameName,
            int score,
            Integer placement,
            boolean winner,
            OffsetDateTime playedAt
    ) {}

    public record FriendRequestCreateDto(
            @NotBlank(message = "Kullanıcı adı zorunludur.")
            String username
    ) {}

    public record FriendItemDto(
            Long friendshipId,
            Long userId,
            String username,
            String avatarId,
            int totalScore,
            int gamesWon
    ) {}

    public record FriendRequestItemDto(
            Long friendshipId,
            Long userId,
            String username,
            String avatarId,
            OffsetDateTime createdAt
    ) {}

    public record SocialOverviewDto(
            List<FriendItemDto> friends,
            List<FriendRequestItemDto> incomingRequests,
            List<FriendRequestItemDto> outgoingRequests
    ) {}

    public record RoomInviteRequestDto(
            @NotBlank(message = "Oda kodu zorunludur.")
            String roomCode
    ) {}

    public record RoomInviteResponseDto(
            String roomCode,
            String invitePath,
            Long invitedUserId,
            String invitedUsername
    ) {}
}
