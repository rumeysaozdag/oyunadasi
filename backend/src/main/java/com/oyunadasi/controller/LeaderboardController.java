package com.oyunadasi.controller;

import com.oyunadasi.dto.SocialDtos.LeaderboardEntryDto;
import com.oyunadasi.service.LeaderboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public List<LeaderboardEntryDto> getLeaderboard(
            @RequestParam(defaultValue = "overall") String period,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return leaderboardService.getLeaderboard(period, limit);
    }
}
