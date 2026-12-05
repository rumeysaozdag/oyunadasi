package com.oyunadasi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyunadasi.entity.GameType;
import com.oyunadasi.repository.GameTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndRoomIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @BeforeEach
    void ensureXoxGameExists() {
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
    }

    @Test
    void registerLoginAndProfileUpdateFlowWorks() throws Exception {
        String registerBody = """
                {
                  "email": "ada@oyunadasi.test",
                  "username": "AdaKaptani",
                  "password": "sifre123",
                  "avatarId": "coral-fox"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value("AdaKaptani"))
                .andExpect(jsonPath("$.user.avatarId").value("coral-fox"));

        // Aynı e-posta ile ikinci kayıt engellenmeli
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isConflict());

        // Giriş yapma
        String loginBody = """
                {
                  "email": "ada@oyunadasi.test",
                  "password": "sifre123"
                }
                """;
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token").asText();

        // Profil güncelleme
        String updateBody = """
                {
                  "username": "AdaKaptani2",
                  "avatarId": "star-whale"
                }
                """;
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("AdaKaptani2"))
                .andExpect(jsonPath("$.avatarId").value("star-whale"));
    }

    @Test
    void fullRoomLifecycleEnforcesCapacityReadyAndHostPermissions() throws Exception {
        String hostToken = createGuestToken("KaptanHost", "palm-turtle");
        String guestToken = createGuestToken("Oyuncu2", "sunny-duck");
        String thirdToken = createGuestToken("Oyuncu3", "lilac-cat");

        // Oda oluşturma
        MvcResult createResult = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameCode\":\"XOX_ARENA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.players.length()").value(1))
                .andReturn();

        JsonNode createdRoom = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String roomCode = createdRoom.get("roomCode").asText();
        assertThat(roomCode).hasSize(6);

        // 2. oyuncu katılıyor
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players.length()").value(2));

        // 3. oyuncu dolu odaya katılamamalı
        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + thirdToken))
                .andExpect(status().isConflict());

        // Host dışındaki oyuncu başlatamamalı
        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isForbidden());

        // Oyuncu hazır olmadan host başlatamamalı
        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isBadRequest());

        // Oyuncu hazır oluyor
        mockMvc.perform(post("/api/rooms/" + roomCode + "/ready")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ready\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players[1].ready").value(true));

        // Host oyunu başlatıyor
        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_GAME"))
                .andExpect(jsonPath("$.matchId").isNumber());

        // Oyuncular odadan ayrılıyor; son oyuncu ayrılınca oda kapanıyor
        mockMvc.perform(post("/api/rooms/" + roomCode + "/leave")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closed").value(false));

        mockMvc.perform(post("/api/rooms/" + roomCode + "/leave")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closed").value(true));

        mockMvc.perform(get("/api/rooms/" + roomCode)
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isNotFound());
    }

    private String createGuestToken(String username, String avatarId) throws Exception {
        String body = """
                {
                  "username": "%s",
                  "avatarId": "%s"
                }
                """.formatted(username, avatarId);
        MvcResult result = mockMvc.perform(post("/api/auth/guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }
}
