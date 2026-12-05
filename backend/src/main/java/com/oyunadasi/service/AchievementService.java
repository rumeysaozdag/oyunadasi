package com.oyunadasi.service;

import com.oyunadasi.dto.SocialDtos.AchievementItemDto;
import com.oyunadasi.entity.Achievement;
import com.oyunadasi.entity.User;
import com.oyunadasi.entity.UserAchievement;
import com.oyunadasi.repository.AchievementRepository;
import com.oyunadasi.repository.UserAchievementRepository;
import com.oyunadasi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AchievementService {

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final UserRepository userRepository;

    public AchievementService(
            AchievementRepository achievementRepository,
            UserAchievementRepository userAchievementRepository,
            UserRepository userRepository
    ) {
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void unlockByCode(User user, String code) {
        Achievement achievement = achievementRepository.findByCode(code).orElse(null);
        if (achievement == null) {
            return;
        }
        if (userAchievementRepository.existsByUserIdAndAchievementId(user.getId(), achievement.getId())) {
            return;
        }

        UserAchievement unlocked = new UserAchievement();
        unlocked.setUser(user);
        unlocked.setAchievement(achievement);
        userAchievementRepository.save(unlocked);

        user.setTotalScore(user.getTotalScore() + Math.max(0, achievement.getPointsReward()));
        userRepository.save(user);
    }

    @Transactional
    public void evaluateAfterMatch(User user, String gameCode, int matchScore, boolean isWinner) {
        if (user.getGamesPlayed() >= 1) {
            unlockByCode(user, "FIRST_ISLAND_STEP");
        }
        if (isWinner || user.getGamesWon() >= 1) {
            unlockByCode(user, "FIRST_VICTORY");
        }
        if ("QUIZ_ARENA".equals(gameCode) && matchScore >= 400) {
            unlockByCode(user, "QUIZ_WHIZ");
        }
    }

    @Transactional(readOnly = true)
    public List<AchievementItemDto> getAchievementsForUser(Long userId) {
        Map<Long, UserAchievement> unlockedByAchievementId = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDesc(userId)
                .stream()
                .collect(Collectors.toMap(
                        ua -> ua.getAchievement().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        return achievementRepository.findAll().stream()
                .map(achievement -> {
                    UserAchievement ua = unlockedByAchievementId.get(achievement.getId());
                    return new AchievementItemDto(
                            achievement.getCode(),
                            achievement.getName(),
                            achievement.getDescription(),
                            achievement.getIcon(),
                            achievement.getPointsReward(),
                            ua != null,
                            ua != null ? ua.getUnlockedAt() : null
                    );
                })
                .toList();
    }
}
