package com.oyunadasi.controller;

import com.oyunadasi.dto.AuthDtos.UpdateProfileRequest;
import com.oyunadasi.dto.AuthDtos.UserProfileDto;
import com.oyunadasi.dto.SocialDtos.AchievementItemDto;
import com.oyunadasi.dto.SocialDtos.MatchHistoryItemDto;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.service.AchievementService;
import com.oyunadasi.service.AuthService;
import com.oyunadasi.service.AvatarCatalog;
import com.oyunadasi.service.AvatarCatalog.AvatarOption;
import com.oyunadasi.service.LeaderboardService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;
    private final AchievementService achievementService;
    private final LeaderboardService leaderboardService;

    public UserController(
            AuthService authService,
            AchievementService achievementService,
            LeaderboardService leaderboardService
    ) {
        this.authService = authService;
        this.achievementService = achievementService;
        this.leaderboardService = leaderboardService;
    }

    @GetMapping("/avatars")
    public List<AvatarOption> listAvatars() {
        return AvatarCatalog.OPTIONS;
    }

    @GetMapping("/me")
    public UserProfileDto getMe(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.getProfile(principal.userId());
    }

    @PutMapping("/me")
    public UserProfileDto updateMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(principal.userId(), request);
    }

    @GetMapping("/me/achievements")
    public List<AchievementItemDto> getMyAchievements(@AuthenticationPrincipal AuthenticatedUser principal) {
        return achievementService.getAchievementsForUser(principal.userId());
    }

    @GetMapping("/me/history")
    public List<MatchHistoryItemDto> getMyHistory(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return leaderboardService.getMatchHistory(principal.userId(), limit);
    }
}
