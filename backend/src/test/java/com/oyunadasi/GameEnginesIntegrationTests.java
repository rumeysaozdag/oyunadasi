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

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GameEnginesIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @BeforeEach
    void seedGames() {
        ensureGame("XOX_ARENA", "XOX Arena", "Strateji", 2, 2);
        ensureGame("QUIZ_ARENA", "Bilgi Arenası", "Bilgi", 2, 4);
        ensureGame("DRAW_AND_GUESS", "Çiz ve Tahmin Et", "Yaratıcılık", 2, 4);
        ensureGame("MEMORY_DUEL", "Hafıza Düellosu", "Hafıza", 2, 4);
        ensureGame("CONNECT_FOUR", "Dörtle Kazan", "Strateji", 2, 2);
    }

    @Test
    void xoxArenaEnforcesTurnOrderDetectsWinAndSupportsRematch() throws Exception {
        PlayerAuth p1 = createGuest("XoxP1");
        PlayerAuth p2 = createGuest("XoxP2");
        String code = startMatch("XOX_ARENA", p1.token, p2.token);

        // Yanlış oyuncu ilk hamleyi yapamamalı
        performAction(code, p2.token, "PLACE_MARK", "{\"index\":0}")
                .andExpect(status().isForbidden());

        // P1: 0, P2: 3, P1: 1, P2: 4, P1: 2 -> P1 kazanır
        performAction(code, p1.token, "PLACE_MARK", "{\"index\":0}").andExpect(status().isOk());
        // Dolu kareye hamle reddedilmeli
        performAction(code, p2.token, "PLACE_MARK", "{\"index\":0}").andExpect(status().isConflict());

        performAction(code, p2.token, "PLACE_MARK", "{\"index\":3}").andExpect(status().isOk());
        performAction(code, p1.token, "PLACE_MARK", "{\"index\":1}").andExpect(status().isOk());
        performAction(code, p2.token, "PLACE_MARK", "{\"index\":4}").andExpect(status().isOk());

        performAction(code, p1.token, "PLACE_MARK", "{\"index\":2}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("FINISHED"))
                .andExpect(jsonPath("$.winnerUserId").value(p1.userId))
                .andExpect(jsonPath("$.draw").value(false));

        // Profil istatistikleri PostgreSQL'e işlenmiş olmalı
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gamesPlayed").value(1))
                .andExpect(jsonPath("$.gamesWon").value(1))
                .andExpect(jsonPath("$.totalScore").value(100));

        // Rematch ile yeni oyun başlamalı
        mockMvc.perform(post("/api/games/sessions/" + code + "/rematch")
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_GAME"));

        mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ACTIVE"));
    }

    @Test
    void quizArenaHidesCorrectAnswerUntilRoundEnds() throws Exception {
        PlayerAuth p1 = createGuest("QuizP1");
        PlayerAuth p2 = createGuest("QuizP2");
        String code = startMatch("QUIZ_ARENA", p1.token, p2.token);

        // Aktif soruda doğru cevap gizli olmalı
        mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isEmpty());

        performAction(code, p1.token, "SUBMIT_ANSWER", "{\"optionIndex\":1}")
                .andExpect(status().isOk());

        // Aynı turda ikinci cevap engellenmeli
        performAction(code, p1.token, "SUBMIT_ANSWER", "{\"optionIndex\":2}")
                .andExpect(status().isConflict());

        // P2 de yanıtlayınca tur biter ve doğru cevap açılır
        performAction(code, p2.token, "SUBMIT_ANSWER", "{\"optionIndex\":2}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ROUND_END"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isNumber());
    }

    @Test
    void drawAndGuessRevealsSecretWordOnlyToDrawer() throws Exception {
        PlayerAuth drawer = createGuest("Drawer1");
        PlayerAuth guesser = createGuest("Guesser1");
        String code = startMatch("DRAW_AND_GUESS", drawer.token, guesser.token);

        MvcResult drawerViewRes = mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + drawer.token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode drawerView = objectMapper.readTree(
                drawerViewRes.getResponse().getContentAsString(StandardCharsets.UTF_8)
        );
        String secretWord = drawerView.get("state").get("secretWord").asText();
        assertThat(secretWord).isNotBlank();

        // Tahminci gizli kelimeyi görememeli
        mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + guesser.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.secretWord").isEmpty())
                .andExpect(jsonPath("$.state.wordHint").isNotEmpty());

        // Çizen kendi kelimesini tahmin edememeli
        performAction(code, drawer.token, "GUESS_WORD", "{\"guess\":\"" + secretWord + "\"}")
                .andExpect(status().isForbidden());

        // Tahminci doğru kelimeyi bildiğinde puan kazanıp sonraki tura geçmeli
        performAction(code, guesser.token, "GUESS_WORD", "{\"guess\":\"" + secretWord + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2));
    }

    @Test
    void memoryDuelMasksUnflippedCardsAndTracksMoves() throws Exception {
        PlayerAuth p1 = createGuest("MemP1");
        PlayerAuth p2 = createGuest("MemP2");
        String code = startMatch("MEMORY_DUEL", p1.token, p2.token);

        MvcResult viewRes = mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cards = objectMapper.readTree(viewRes.getResponse().getContentAsString())
                .get("state").get("cards");
        assertThat(cards).hasSize(12);
        assertThat(cards.get(0).isNull()).isTrue();

        // Sıra dışı oyuncu kart açamamalı
        performAction(code, p2.token, "FLIP_CARD", "{\"index\":0}")
                .andExpect(status().isForbidden());

        // P1 iki kart açar
        performAction(code, p1.token, "FLIP_CARD", "{\"index\":0}").andExpect(status().isOk());
        performAction(code, p1.token, "FLIP_CARD", "{\"index\":1}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.moves").value(1));
    }

    @Test
    void connectFourEnforcesTurnsGravityColumnLimitAndWinDetection() throws Exception {
        PlayerAuth p1 = createGuest("C4P1");
        PlayerAuth p2 = createGuest("C4P2");
        String code = startMatch("CONNECT_FOUR", p1.token, p2.token);

        // Başlangıç tahtası 6x7 (42 hücre) ve boş olmalı
        MvcResult initRes = mockMvc.perform(get("/api/games/sessions/" + code)
                        .header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.rows").value(6))
                .andExpect(jsonPath("$.state.cols").value(7))
                .andExpect(jsonPath("$.state.lastMove").isEmpty())
                .andReturn();
        JsonNode initState = objectMapper.readTree(initRes.getResponse().getContentAsString()).get("state");
        assertThat(initState.get("board")).hasSize(42);
        assertThat(initState.get("playerNumbers").get(String.valueOf(p1.userId)).asInt()).isEqualTo(1);
        assertThat(initState.get("playerNumbers").get(String.valueOf(p2.userId)).asInt()).isEqualTo(2);

        // Sıra dışı oyuncu ilk hamleyi yapamamalı
        performAction(code, p2.token, "DROP_DISC", "{\"column\":0}")
                .andExpect(status().isForbidden());

        // Sınır dışı sütun reddedilmeli
        performAction(code, p1.token, "DROP_DISC", "{\"column\":7}")
                .andExpect(status().isBadRequest());

        // Yerçekimi: P1 sütun 0'a bıraktığında en alt satıra (row=5, index=35) düşmeli
        performAction(code, p1.token, "DROP_DISC", "{\"column\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.board[35]").value(1))
                .andExpect(jsonPath("$.state.lastMove.row").value(5))
                .andExpect(jsonPath("$.state.lastMove.col").value(0))
                .andExpect(jsonPath("$.state.lastMove.index").value(35));

        // Sütun 6'yı dönüşümlü olarak tamamen doldur (6 disk)
        performAction(code, p2.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":6}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.lastMove.row").value(0))
                .andExpect(jsonPath("$.state.lastMove.col").value(6));

        // Dolu sütuna hamle 409 Conflict ile reddedilmeli
        performAction(code, p2.token, "DROP_DISC", "{\"column\":6}")
                .andExpect(status().isConflict());

        // P2 sütun 5'e oynar; P1 alt satırda yatay 4'lüyü (0,1,2,3) tamamlar
        performAction(code, p2.token, "DROP_DISC", "{\"column\":5}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":1}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":5}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":2}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":5}").andExpect(status().isOk());

        MvcResult winRes = performAction(code, p1.token, "DROP_DISC", "{\"column\":3}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("FINISHED"))
                .andExpect(jsonPath("$.winnerUserId").value(p1.userId))
                .andExpect(jsonPath("$.draw").value(false))
                .andExpect(jsonPath("$.scores." + p1.userId).value(120))
                .andExpect(jsonPath("$.state.lastMove.row").value(5))
                .andExpect(jsonPath("$.state.lastMove.col").value(3))
                .andExpect(jsonPath("$.state.lastMove.index").value(38))
                .andReturn();

        JsonNode winningCells = objectMapper.readTree(winRes.getResponse().getContentAsString())
                .get("state").get("winningCells");
        assertThat(winningCells).hasSize(4);
        assertThat(winningCells.toString()).isEqualTo("[35,36,37,38]");

        // Kazanılan skor ve istatistikler kullanıcı profiline yansımış olmalı
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + p1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gamesPlayed").value(1))
                .andExpect(jsonPath("$.gamesWon").value(1))
                .andExpect(jsonPath("$.totalScore").value(120));
    }

    @Test
    void connectFourDetectsDiagonalWin() throws Exception {
        PlayerAuth p1 = createGuest("C4Diag1");
        PlayerAuth p2 = createGuest("C4Diag2");
        String code = startMatch("CONNECT_FOUR", p1.token, p2.token);

        // P1 çapraz 4'lü kurar: (5,0)=35, (4,1)=29, (3,2)=23, (2,3)=17
        performAction(code, p1.token, "DROP_DISC", "{\"column\":0}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":1}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":1}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":2}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":2}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":3}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":2}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":3}").andExpect(status().isOk());
        performAction(code, p1.token, "DROP_DISC", "{\"column\":3}").andExpect(status().isOk());
        performAction(code, p2.token, "DROP_DISC", "{\"column\":6}").andExpect(status().isOk());

        MvcResult winRes = performAction(code, p1.token, "DROP_DISC", "{\"column\":3}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("FINISHED"))
                .andExpect(jsonPath("$.winnerUserId").value(p1.userId))
                .andExpect(jsonPath("$.draw").value(false))
                .andExpect(jsonPath("$.scores." + p1.userId).value(120))
                .andReturn();

        JsonNode winningCells = objectMapper.readTree(winRes.getResponse().getContentAsString())
                .get("state").get("winningCells");
        assertThat(winningCells).hasSize(4);
        assertThat(winningCells.toString()).isEqualTo("[17,23,29,35]");
    }

    private record PlayerAuth(Long userId, String token) {}

    private PlayerAuth createGuest(String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"avatarId\":\"palm-turtle\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return new PlayerAuth(root.get("user").get("id").asLong(), root.get("token").asText());
    }

    private String startMatch(String gameCode, String hostToken, String guestToken) throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameCode\":\"" + gameCode + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String roomCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .get("roomCode").asText();

        mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/rooms/" + roomCode + "/ready")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ready\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk());

        return roomCode;
    }

    private org.springframework.test.web.servlet.ResultActions performAction(
            String roomCode,
            String token,
            String actionType,
            String payloadJson
    ) throws Exception {
        String body = """
                {
                  "actionType": "%s",
                  "payload": %s
                }
                """.formatted(actionType, payloadJson);
        return mockMvc.perform(post("/api/games/sessions/" + roomCode + "/action")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void ensureGame(String code, String name, String category, int min, int max) {
        if (gameTypeRepository.findByCode(code).isEmpty()) {
            GameType gt = new GameType();
            gt.setCode(code);
            gt.setName(name);
            gt.setDescription(name + " açıklama");
            gt.setCategory(category);
            gt.setMinPlayers(min);
            gt.setMaxPlayers(max);
            gt.setThemeColor("#9B7BFF");
            gt.setActive(true);
            gameTypeRepository.save(gt);
        }
    }
}
