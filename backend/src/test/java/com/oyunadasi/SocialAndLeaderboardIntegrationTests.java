package com.oyunadasi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyunadasi.entity.Achievement;
import com.oyunadasi.entity.GameType;
import com.oyunadasi.repository.AchievementRepository;
import com.oyunadasi.repository.GameTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SocialAndLeaderboardIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @Autowired
    private AchievementRepository achievementRepository;

    @BeforeEach
    void seedData() {
        if (gameTypeRepository.findByCode("XOX_ARENA").isEmpty()) {
            GameType xox = new GameType();
            xox.setCode("XOX_ARENA");
            xox.setName("XOX Arena");
            xox.setDescription("İki kişilik strateji oyunu.");
            xox.setCategory("Strateji");
            xox.setMinPlayers(2);
            xox.setMaxPlayers(2);
            xox.setThemeColor("#9B7BFF");
            xox.setActive(true);
            gameTypeRepository.save(xox);
        }

        ensureAchievement("SOCIAL_CAPTAIN", "Oda Kaptanı", "İlk odanı oluştur.", "users", 75);
        ensureAchievement("FIRST_ISLAND_STEP", "Ada Kaşifi", "İlk oyununu tamamla.", "compass", 50);
        ensureAchievement("FIRST_VICTORY", "İlk Zafer", "Bir oyunda birinci ol.", "trophy", 100);
    }

    @Test
    void achievementsHistoryAndLeaderboardUpdateAfterMatch() throws Exception {
        PlayerAuth p1 = createGuest("SosyalKaptan");
        PlayerAuth p2 = createGuest("SosyalRakip");

        // Oda oluştur (SOCIAL_CAPTAIN açılmalı -> +75 puan)
        MvcResult createRes = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + p1.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameCode\":\"XOX_ARENA\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String roomCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .get("roomCode").asText();

        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + p2.token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/rooms/" + roomCode + "/ready")
                        .header("Authorization", "Bearer " + p2.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ready\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk());

        // P1 XOX maçını kazanıyor -> +100 oyun puanı +50 FIRST_ISLAND_STEP +100 FIRST_VICTORY = 325 puan
        performAction(roomCode, p1.token, "PLACE_MARK", 0);
        performAction(roomCode, p2.token, "PLACE_MARK", 3);
        performAction(roomCode, p1.token, "PLACE_MARK", 1);
        performAction(roomCode, p2.token, "PLACE_MARK", 4);
        performAction(roomCode, p1.token, "PLACE_MARK", 2);

        // Rozetler doğrulanır
        mockMvc.perform(get("/api/users/me/achievements")
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='SOCIAL_CAPTAIN')].unlocked", hasItem(true)))
                .andExpect(jsonPath("$[?(@.code=='FIRST_ISLAND_STEP')].unlocked", hasItem(true)))
                .andExpect(jsonPath("$[?(@.code=='FIRST_VICTORY')].unlocked", hasItem(true)));

        // Oyun geçmişi doğrulanır
        mockMvc.perform(get("/api/users/me/history")
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomCode").value(roomCode))
                .andExpect(jsonPath("$[0].winner").value(true))
                .andExpect(jsonPath("$[0].score").value(100));

        // Genel ve haftalık liderlik tabloları doğrulanır
        mockMvc.perform(get("/api/leaderboard?period=overall"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(p1.userId))
                .andExpect(jsonPath("$[0].totalScore").value(325));

        mockMvc.perform(get("/api/leaderboard?period=weekly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].userId", hasItem(p1.userId.intValue())))
                .andExpect(jsonPath("$[?(@.userId==" + p1.userId + ")].totalScore", hasItem(100)));
    }

    @Test
    void friendshipAndRoomInviteLifecycleWorks() throws Exception {
        PlayerAuth alice = createGuest("AdaAlice");
        PlayerAuth bob = createGuest("AdaBob");

        // İstek gönder
        MvcResult reqRes = mockMvc.perform(post("/api/friends/request")
                        .header("Authorization", "Bearer " + alice.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + bob.username + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long friendshipId = objectMapper.readTree(reqRes.getResponse().getContentAsString())
                .get("friendshipId").asLong();

        // Bob kabul eder
        mockMvc.perform(post("/api/friends/" + friendshipId + "/accept")
                        .header("Authorization", "Bearer " + bob.token))
                .andExpect(status().isNoContent());

        // Arkadaş listesinde görünür
        mockMvc.perform(get("/api/friends")
                        .header("Authorization", "Bearer " + alice.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friends[0].userId").value(bob.userId));

        // Alice oda kurup Bob'u davet eder
        MvcResult roomRes = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + alice.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameCode\":\"XOX_ARENA\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String roomCode = objectMapper.readTree(roomRes.getResponse().getContentAsString())
                .get("roomCode").asText();

        mockMvc.perform(post("/api/friends/" + bob.userId + "/invite")
                        .header("Authorization", "Bearer " + alice.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomCode\":\"" + roomCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomCode").value(roomCode))
                .andExpect(jsonPath("$.invitedUserId").value(bob.userId));

        // Arkadaşlıktan çıkarma
        mockMvc.perform(delete("/api/friends/" + friendshipId)
                        .header("Authorization", "Bearer " + alice.token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/friends")
                        .header("Authorization", "Bearer " + alice.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.friends.length()").value(0));
    }

    private record PlayerAuth(Long userId, String username, String token) {}

    private PlayerAuth createGuest(String baseName) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + baseName + "\",\"avatarId\":\"coral-fox\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return new PlayerAuth(
                root.get("user").get("id").asLong(),
                root.get("user").get("username").asText(),
                root.get("token").asText()
        );
    }

    private void performAction(String roomCode, String token, String actionType, int index) throws Exception {
        mockMvc.perform(post("/api/games/sessions/" + roomCode + "/action")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actionType\":\"" + actionType + "\",\"payload\":{\"index\":" + index + "}}"))
                .andExpect(status().isOk());
    }

    private void ensureAchievement(String code, String name, String desc, String icon, int reward) {
        if (achievementRepository.findByCode(code).isEmpty()) {
            Achievement a = new Achievement();
            a.setCode(code);
            a.setName(name);
            a.setDescription(desc);
            a.setIcon(icon);
            a.setPointsReward(reward);
            achievementRepository.save(a);
        }
    }
}
