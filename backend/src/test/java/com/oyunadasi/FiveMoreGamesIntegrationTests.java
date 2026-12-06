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
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FiveMoreGamesIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @BeforeEach
    void seedFiveMoreGames() {
        ensureGame("BATTLESHIP", "Amiral Battı: Ada Filosu", "Strateji", 2, 2, "#7DD3FC");
        ensureGame("WORDLE_DUEL", "Wordle Düellosu", "Kelime", 2, 4, "#86EFAC");
        ensureGame("EMOJI_GUESS", "Emoji Bilmecesi", "Eğlence", 2, 4, "#FDE047");
        ensureGame("RPS_BLITZ", "Blöf Taş-Kağıt-Makas", "Blöf & Hız", 2, 4, "#F9A8D4");
        ensureGame("HOT_POTATO", "Bomba Patlamadan", "Parti & Hız", 2, 4, "#FCA5A5");
    }

    @Test
    void battleshipMasksOpponentShipsEnforcesTurnAndRecordsShot() throws Exception {
        PlayerAuth p1 = createGuest("FleetP1");
        PlayerAuth p2 = createGuest("FleetP2");
        String code = startMatch("BATTLESHIP", p1, List.of(p2));

        JsonNode p1View = fetchSession(code, p1.token);
        JsonNode p2View = fetchSession(code, p2.token);

        assertThat(p1View.get("gameCode").asText()).isEqualTo("BATTLESHIP");
        assertThat(p1View.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(p1View.get("turnUserId").asLong()).isEqualTo(p1.userId);
        assertThat(p1View.get("state").get("boardSize").asInt()).isEqualTo(6);

        // Anti-cheat: her oyuncu kendi 7 gemi hücresini görür; allShips ve ham ships gizli kalır
        assertThat(p1View.get("state").get("myShips")).hasSize(7);
        assertThat(p2View.get("state").get("myShips")).hasSize(7);
        assertThat(p1View.get("state").get("allShips").isNull()).isTrue();
        assertThat(p1View.get("state").has("ships")).isFalse();

        // Sıra dışı oyuncu ateş edememeli
        performAction(code, p2.token, "FIRE", "{\"index\":0}")
                .andExpect(status().isForbidden());

        // Geçerli atış HIT veya MISS olarak kaydedilmeli
        MvcResult fireRes = performAction(code, p1.token, "FIRE", "{\"index\":0}")
                .andExpect(status().isOk())
                .andReturn();
        JsonNode afterFire = readJson(fireRes);
        String shotResult = afterFire.get("state").get("enemyShots").get("0").asText();
        assertThat(shotResult).isIn("HIT", "MISS");
        assertThat(afterFire.get("state").get("lastShot").get("index").asInt()).isEqualTo(0);
        assertThat(afterFire.get("state").get("lastShot").get("shooterId").asLong()).isEqualTo(p1.userId);

        if ("HIT".equals(shotResult)) {
            assertThat(afterFire.get("turnUserId").asLong()).isEqualTo(p1.userId);
            assertThat(afterFire.get("scores").get(String.valueOf(p1.userId)).asInt()).isEqualTo(25);
            assertThat(afterFire.get("state").get("remainingShipCells").get(String.valueOf(p2.userId)).asInt())
                    .isEqualTo(6);
        } else {
            assertThat(afterFire.get("turnUserId").asLong()).isEqualTo(p2.userId);
            assertThat(afterFire.get("state").get("remainingShipCells").get(String.valueOf(p2.userId)).asInt())
                    .isEqualTo(7);
        }
    }

    @Test
    void wordleDuelMasksSecretWordAndEvaluatesFiveLetterGuess() throws Exception {
        PlayerAuth p1 = createGuest("WordleP1");
        PlayerAuth p2 = createGuest("WordleP2");
        String code = startMatch("WORDLE_DUEL", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("WORDLE_DUEL");
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("state").get("wordLength").asInt()).isEqualTo(5);
        assertThat(init.get("state").get("maxAttempts").asInt()).isEqualTo(6);
        // Anti-cheat: aktif oyunda gizli kelime görünmemeli
        assertThat(init.get("state").get("secretWord").isNull()).isTrue();

        MvcResult guessRes = performAction(code, p1.token, "SUBMIT_GUESS", "{\"word\":\"ARMUT\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.myGuesses.length()").value(1))
                .andExpect(jsonPath("$.state.myGuesses[0].statuses.length()").value(5))
                .andExpect(jsonPath("$.state.playerProgress." + p1.userId + ".attempts").value(1))
                .andReturn();

        JsonNode afterGuess = readJson(guessRes);
        for (JsonNode st : afterGuess.get("state").get("myGuesses").get(0).get("statuses")) {
            assertThat(st.asText()).isIn("CORRECT", "PRESENT", "ABSENT");
        }

        // Rakip oyuncu P1'in tahmin harflerini ve gizli kelimeyi görmemeli
        JsonNode p2View = fetchSession(code, p2.token);
        assertThat(p2View.get("state").get("myGuesses")).isEmpty();
        assertThat(p2View.get("state").get("playerProgress").get(String.valueOf(p1.userId)).get("attempts").asInt())
                .isEqualTo(1);
        assertThat(p2View.get("state").get("secretWord").isNull()).isTrue();
    }

    @Test
    void emojiGuessMasksCorrectOptionWhileActiveAndRevealsOnRoundEnd() throws Exception {
        PlayerAuth p1 = createGuest("EmojiP1");
        PlayerAuth p2 = createGuest("EmojiP2");
        String code = startMatch("EMOJI_GUESS", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("EMOJI_GUESS");
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("state").get("correctOptionIndex").isNull()).isTrue();
        assertThat(init.get("state").get("options")).hasSize(4);
        assertThat(init.get("state").get("emojis").asText()).isNotBlank();

        // İlk oyuncu cevaplayınca tur aktif ve doğru şık hâlâ gizli kalır
        performAction(code, p1.token, "SUBMIT_ANSWER", "{\"optionIndex\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.myAnswer").value(0))
                .andExpect(jsonPath("$.state.correctOptionIndex").isEmpty());

        // Tüm oyuncular cevaplayınca ROUND_END olur ve correctOptionIndex açıklanır
        MvcResult revealRes = performAction(code, p2.token, "SUBMIT_ANSWER", "{\"optionIndex\":1}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ROUND_END"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isNumber())
                .andReturn();
        int revealedIndex = readJson(revealRes).get("state").get("correctOptionIndex").asInt();
        assertThat(revealedIndex).isBetween(0, 3);

        // Sonraki turda doğru şık tekrar gizlenir
        performAction(code, p1.token, "NEXT_ROUND", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isEmpty());
    }

    @Test
    void rpsBlitzHidesMovesUntilAllChooseThenRevealsAndUpdatesScores() throws Exception {
        PlayerAuth p1 = createGuest("RpsP1");
        PlayerAuth p2 = createGuest("RpsP2");
        String code = startMatch("RPS_BLITZ", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("RPS_BLITZ");
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("state").get("revealedMoves").isNull()).isTrue();

        // 1. oyuncu seçim yaptığında hamleler hâlâ gizli olmalı
        performAction(code, p1.token, "CHOOSE_MOVE", "{\"move\":\"ROCK\",\"doubleDown\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.myMove").value("ROCK"))
                .andExpect(jsonPath("$.state.myDoubleDown").value(true))
                .andExpect(jsonPath("$.state.revealedMoves").isEmpty());

        // 2. oyuncu seçim yapınca hamleler açılır ve 2x blöf puanı (80) güncellenir
        performAction(code, p2.token, "CHOOSE_MOVE", "{\"move\":\"SCISSORS\",\"doubleDown\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ROUND_END"))
                .andExpect(jsonPath("$.state.revealedMoves." + p1.userId + ".move").value("ROCK"))
                .andExpect(jsonPath("$.state.revealedMoves." + p2.userId + ".move").value("SCISSORS"))
                .andExpect(jsonPath("$.state.revealedMoves." + p1.userId + ".delta").value(80))
                .andExpect(jsonPath("$.scores." + p1.userId).value(80))
                .andExpect(jsonPath("$.scores." + p2.userId).value(0));

        // Sonraki turda revealedMoves yeniden gizlenir
        performAction(code, p1.token, "NEXT_ROUND", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.revealedMoves").isEmpty());
    }

    @Test
    void hotPotatoHidesFuseEnforcesHolderAndPassesValidWord() throws Exception {
        PlayerAuth p1 = createGuest("PotatoP1");
        PlayerAuth p2 = createGuest("PotatoP2");
        String code = startMatch("HOT_POTATO", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("HOT_POTATO");
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");

        // Anti-cheat: kesin patlama zamanı (explodeAtEpochMs) dışarı sızmamalı
        assertThat(init.get("state").has("explodeAtEpochMs")).isFalse();
        assertThat(init.get("state").get("lives").get(String.valueOf(p1.userId)).asInt()).isEqualTo(3);
        assertThat(init.get("state").get("lives").get(String.valueOf(p2.userId)).asInt()).isEqualTo(3);

        String syllable = init.get("state").get("syllable").asText();
        assertThat(syllable).isNotBlank();

        long holderId = init.get("turnUserId").asLong();
        PlayerAuth holder = holderId == p1.userId ? p1 : p2;
        PlayerAuth nonHolder = holderId == p1.userId ? p2 : p1;
        String validWord = syllable + "LAR";

        // Bomba elinde olmayan oyuncu pas verememeli
        performAction(code, nonHolder.token, "PASS_BOMB", "{\"word\":\"" + validWord + "\"}")
                .andExpect(status().isForbidden());

        // Bomba sahibi geçerli kelimeyle bombayı bir sonraki oyuncuya paslar
        MvcResult passRes = performAction(code, holder.token, "PASS_BOMB", "{\"word\":\"" + validWord + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnUserId").value(nonHolder.userId))
                .andExpect(jsonPath("$.scores." + holder.userId).value(25))
                .andExpect(jsonPath("$.state.usedWords.length()").value(1))
                .andReturn();

        JsonNode afterPass = readJson(passRes);
        assertThat(afterPass.get("state").has("explodeAtEpochMs")).isFalse();
    }

    private record PlayerAuth(Long userId, String token) {}

    private PlayerAuth createGuest(String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"avatarId\":\"palm-turtle\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = readJson(res);
        return new PlayerAuth(root.get("user").get("id").asLong(), root.get("token").asText());
    }

    private String startMatch(String gameCode, PlayerAuth host, List<PlayerAuth> guests) throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + host.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameCode\":\"" + gameCode + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String roomCode = readJson(createRes).get("roomCode").asText();

        for (PlayerAuth guest : guests) {
            mockMvc.perform(post("/api/rooms/" + roomCode + "/join")
                            .header("Authorization", "Bearer " + guest.token))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/rooms/" + roomCode + "/ready")
                            .header("Authorization", "Bearer " + guest.token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ready\":true}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/rooms/" + roomCode + "/start")
                        .header("Authorization", "Bearer " + host.token))
                .andExpect(status().isOk());

        return roomCode;
    }

    private JsonNode fetchSession(String roomCode, String token) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/games/sessions/" + roomCode)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return readJson(res);
    }

    private ResultActions performAction(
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
                .characterEncoding(StandardCharsets.UTF_8)
                .content(body));
    }

    private JsonNode readJson(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private void ensureGame(String code, String name, String category, int min, int max, String color) {
        if (gameTypeRepository.findByCode(code).isEmpty()) {
            GameType gt = new GameType();
            gt.setCode(code);
            gt.setName(name);
            gt.setDescription(name + " açıklama");
            gt.setCategory(category);
            gt.setMinPlayers(min);
            gt.setMaxPlayers(max);
            gt.setThemeColor(color);
            gt.setActive(true);
            gameTypeRepository.save(gt);
        }
    }
}
