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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NineNewGamesIntegrationTests {

    private static final Map<String, String> TURKISH_SAMPLE_WORDS = Map.ofEntries(
            Map.entry("A", "ARMUT"),
            Map.entry("E", "ELMA"),
            Map.entry("Z", "ZEBRA"),
            Map.entry("Ş", "ŞAPKA"),
            Map.entry("N", "NARENCİYE"),
            Map.entry("K", "KALEM"),
            Map.entry("M", "MASA"),
            Map.entry("R", "RADYO"),
            Map.entry("T", "TABLO"),
            Map.entry("İ", "İSTANBUL"),
            Map.entry("I", "IRMAK"),
            Map.entry("O", "ORMAN"),
            Map.entry("Ö", "ÖRDEK"),
            Map.entry("U", "UÇAK"),
            Map.entry("Ü", "ÜZÜM")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @BeforeEach
    void seedNineNewGames() {
        ensureGame("LUDO", "Ludo (Kızma Birader)", "Masa Oyunu", 2, 4, "#FFD97A");
        ensureGame("CARD_WAR", "Kart Savaşı", "Kart", 2, 4, "#FFB8C8");
        ensureGame("SNAKES_LADDERS", "Yılanlar ve Merdivenler", "Masa Oyunu", 2, 4, "#A7F3D0");
        ensureGame("DESCRIBE_IT", "Anlat Bakalım", "Kelime", 2, 4, "#E2D6FF");
        ensureGame("REFLEX_DUEL", "Refleks Savaşı", "Hız", 2, 4, "#C4B5FD");
        ensureGame("WORD_CHAIN", "Kelime Zinciri", "Kelime", 2, 4, "#99F6E4");
        ensureGame("TRUTH_OR_DARE", "Doğruluk mu Cesaret mi?", "Parti", 2, 4, "#FBCFE8");
        ensureGame("GUESS_SONG", "Şarkıyı Bil", "Müzik", 2, 4, "#BAE6FD");
        ensureGame("SECRET_TRAITOR", "Gizli Hain", "Sosyal Çıkarım", 3, 4, "#FCA5A5");
    }

    @Test
    void ludoInitializesEnforcesTurnAndHandlesRollOrMove() throws Exception {
        PlayerAuth p1 = createGuest("LudoP1");
        PlayerAuth p2 = createGuest("LudoP2");
        String code = startMatch("LUDO", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("LUDO");
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("turnUserId").asLong()).isEqualTo(p1.userId);
        assertThat(init.get("state").get("trackLength").asInt()).isEqualTo(28);

        // Sıra dışı oyuncu zar atamamalı
        performAction(code, p2.token, "ROLL_DICE", "{}")
                .andExpect(status().isForbidden());

        MvcResult rollRes = performAction(code, p1.token, "ROLL_DICE", "{}")
                .andExpect(status().isOk())
                .andReturn();
        JsonNode afterRoll = readJson(rollRes);
        int lastRoll = afterRoll.get("state").get("lastRoll").asInt();
        assertThat(lastRoll).isBetween(1, 6);

        if (!afterRoll.get("state").get("pendingDice").isNull()) {
            // 6 geldiyse piyon 0 çıkarılabilir ve ekstra tur kazanılır
            performAction(code, p1.token, "MOVE_TOKEN", "{\"tokenIndex\":0}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.state.tokens." + p1.userId + "[0]").value(0))
                    .andExpect(jsonPath("$.turnUserId").value(p1.userId));
        } else {
            // 1-5 geldiyse oynanacak taş yok, sıra P2'ye geçer
            assertThat(afterRoll.get("turnUserId").asLong()).isEqualTo(p2.userId);
        }
    }

    @Test
    void cardWarMasksOpponentHandsAndProcessesDrawAction() throws Exception {
        PlayerAuth p1 = createGuest("CardP1");
        PlayerAuth p2 = createGuest("CardP2");
        String code = startMatch("CARD_WAR", p1, List.of(p2));

        JsonNode p1View = fetchSession(code, p1.token);
        JsonNode p2View = fetchSession(code, p2.token);

        // Anti-cheat: her oyuncu sadece kendi 5 kartını görmeli, ham hands/deck sızmamalı
        assertThat(p1View.get("state").get("myHand")).hasSize(5);
        assertThat(p2View.get("state").get("myHand")).hasSize(5);
        assertThat(p1View.get("state").has("hands")).isFalse();
        assertThat(p1View.get("state").has("deck")).isFalse();
        assertThat(p1View.get("state").get("handCounts").get(String.valueOf(p1.userId)).asInt()).isEqualTo(5);
        assertThat(p1View.get("state").get("handCounts").get(String.valueOf(p2.userId)).asInt()).isEqualTo(5);
        assertThat(p1View.get("state").get("topCard").get("color").asText()).isNotBlank();

        // Sıra dışı oyuncu kart çekememeli
        performAction(code, p2.token, "DRAW_CARD", "{}")
                .andExpect(status().isForbidden());

        // P1 kart çeker -> eli 6 karta çıkar ve sıra P2'ye geçer
        performAction(code, p1.token, "DRAW_CARD", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnUserId").value(p2.userId))
                .andExpect(jsonPath("$.state.handCounts." + p1.userId).value(6));
    }

    @Test
    void snakesAndLaddersEnforcesTurnAndAdvancesPosition() throws Exception {
        PlayerAuth p1 = createGuest("SnakeP1");
        PlayerAuth p2 = createGuest("SnakeP2");
        String code = startMatch("SNAKES_LADDERS", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("gameCode").asText()).isEqualTo("SNAKES_LADDERS");
        assertThat(init.get("state").get("boardSize").asInt()).isEqualTo(50);
        assertThat(init.get("state").get("positions").get(String.valueOf(p1.userId)).asInt()).isEqualTo(0);

        performAction(code, p2.token, "ROLL_DICE", "{}")
                .andExpect(status().isForbidden());

        MvcResult rollRes = performAction(code, p1.token, "ROLL_DICE", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnUserId").value(p2.userId))
                .andReturn();

        JsonNode afterRoll = readJson(rollRes);
        assertThat(afterRoll.get("state").get("lastRoll").asInt()).isBetween(1, 6);
        assertThat(afterRoll.get("state").get("positions").get(String.valueOf(p1.userId)).asInt())
                .isGreaterThan(0);
    }

    @Test
    void describeItMasksSecretWordEnforcesForbiddenWordsAndScoresGuess() throws Exception {
        PlayerAuth describer = createGuest("DescP1");
        PlayerAuth guesser = createGuest("DescP2");
        String code = startMatch("DESCRIBE_IT", describer, List.of(guesser));

        JsonNode describerView = fetchSession(code, describer.token);
        String secretWord = describerView.get("state").get("secretWord").asText();
        JsonNode forbiddenWords = describerView.get("state").get("forbiddenWords");
        assertThat(secretWord).isNotBlank();
        assertThat(forbiddenWords.size()).isGreaterThanOrEqualTo(3);

        // Anti-cheat: tahminci gizli kelimeyi ve yasaklı kelimeleri görememeli
        JsonNode guesserView = fetchSession(code, guesser.token);
        assertThat(guesserView.get("state").get("secretWord").isNull()).isTrue();
        assertThat(guesserView.get("state").get("forbiddenWords")).isEmpty();
        assertThat(guesserView.get("state").get("wordLength").asInt()).isEqualTo(secretWord.length());

        // Yasaklı kelime kullanımı 400 ile engellenmeli
        String forbidden = forbiddenWords.get(0).asText();
        performAction(code, describer.token, "SEND_CLUE", "{\"clue\":\"" + forbidden + "\"}")
                .andExpect(status().isBadRequest());

        // Güvenli ipucu kabul edilmeli
        performAction(code, describer.token, "SEND_CLUE", "{\"clue\":\"Özel bir ada objesi\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.clues[0].text").value("Özel bir ada objesi"));

        // Anlatıcı kendi kelimesini tahmin edememeli
        performAction(code, describer.token, "GUESS_WORD", "{\"guess\":\"" + secretWord + "\"}")
                .andExpect(status().isForbidden());

        // Tahminci doğru kelimeyi bilince +110 / +50 puan ve 2. tura geçiş
        performAction(code, guesser.token, "GUESS_WORD", "{\"guess\":\"" + secretWord + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.scores." + guesser.userId).value(110))
                .andExpect(jsonPath("$.scores." + describer.userId).value(50));
    }

    @Test
    void wordChainValidatesStartingLetterScoresWordAndSupportsPass() throws Exception {
        PlayerAuth p1 = createGuest("ChainP1");
        PlayerAuth p2 = createGuest("ChainP2");
        String code = startMatch("WORD_CHAIN", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        String requiredLetter = init.get("state").get("requiredLetter").asText();
        assertThat(requiredLetter).isNotBlank();

        // Yanlış harfle başlayan kelime reddedilmeli
        String wrongWord = requiredLetter.equals("B") ? "KALEM" : "BALON";
        performAction(code, p1.token, "SUBMIT_WORD", "{\"word\":\"" + wrongWord + "\"}")
                .andExpect(status().isBadRequest());

        // Geçerli Türkçe kelime kabul edilmeli ve puan eklenmeli
        String validWord = TURKISH_SAMPLE_WORDS.getOrDefault(requiredLetter, requiredLetter + "LAMBA");
        int expectedPoints = 25 + validWord.length() * 3;

        performAction(code, p1.token, "SUBMIT_WORD", "{\"word\":\"" + validWord + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnUserId").value(p2.userId))
                .andExpect(jsonPath("$.state.wordsAdded").value(1))
                .andExpect(jsonPath("$.scores." + p1.userId).value(expectedPoints));

        // P2 pas geçebilir
        performAction(code, p2.token, "PASS_TURN", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnUserId").value(p1.userId));
    }

    @Test
    void truthOrDareRunsChooseRespondAndVoteCycle() throws Exception {
        PlayerAuth p1 = createGuest("TodP1");
        PlayerAuth p2 = createGuest("TodP2");
        String code = startMatch("TRUTH_OR_DARE", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("state").get("step").asText()).isEqualTo("CHOOSE");
        assertThat(init.get("turnUserId").asLong()).isEqualTo(p1.userId);

        // Sıra dışı oyuncu seçim yapamamalı
        performAction(code, p2.token, "CHOOSE_MODE", "{\"mode\":\"TRUTH\"}")
                .andExpect(status().isForbidden());

        performAction(code, p1.token, "CHOOSE_MODE", "{\"mode\":\"TRUTH\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.step").value("RESPOND"))
                .andExpect(jsonPath("$.state.currentPrompt").isNotEmpty());

        performAction(code, p1.token, "COMPLETE_PROMPT", "{\"response\":\"En sevdiğim oyun OyunAdası!\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.step").value("VOTE"))
                .andExpect(jsonPath("$.scores." + p1.userId).value(40));

        // Aktif oyuncu kendine oy verememeli
        performAction(code, p1.token, "VOTE_AWESOME", "{\"liked\":true}")
                .andExpect(status().isForbidden());

        // P2 beğenince +15 bonus verilir ve 2. tura geçilir
        performAction(code, p2.token, "VOTE_AWESOME", "{\"liked\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scores." + p1.userId).value(55))
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.turnUserId").value(p2.userId))
                .andExpect(jsonPath("$.state.step").value("CHOOSE"));
    }

    @Test
    void reflexDuelRecordsEarlyTapCompletesRoundAndAdvances() throws Exception {
        PlayerAuth p1 = createGuest("ReflexP1");
        PlayerAuth p2 = createGuest("ReflexP2");
        String code = startMatch("REFLEX_DUEL", p1, List.of(p2));

        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("state").get("goAtEpochMs").asLong()).isGreaterThan(0L);

        // Yeşil sinyalden önce basınca erken basma (foul) kaydedilmeli
        performAction(code, p1.token, "TAP", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.myTap.foul").value(true))
                .andExpect(jsonPath("$.state.myTap.reactionMs").value(-1));

        // Aynı turda tekrar basma reddedilmeli
        performAction(code, p1.token, "TAP", "{}")
                .andExpect(status().isConflict());

        // P2 de basınca tur ROUND_END olur
        performAction(code, p2.token, "TAP", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ROUND_END"));

        // Sonraki tura geçiş
        performAction(code, p1.token, "NEXT_ROUND", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.phase").value("ACTIVE"));
    }

    @Test
    void guessSongMasksCorrectAnswerWhileActiveAndRevealsOnRoundEnd() throws Exception {
        PlayerAuth p1 = createGuest("SongP1");
        PlayerAuth p2 = createGuest("SongP2");
        String code = startMatch("GUESS_SONG", p1, List.of(p2));

        // Anti-cheat: aktif turda correctOptionIndex gizli olmalı
        JsonNode init = fetchSession(code, p1.token);
        assertThat(init.get("phase").asText()).isEqualTo("ACTIVE");
        assertThat(init.get("state").get("correctOptionIndex").isNull()).isTrue();
        assertThat(init.get("state").get("options")).hasSize(4);
        assertThat(init.get("state").get("melodyNotes").size()).isGreaterThan(0);

        performAction(code, p1.token, "SUBMIT_ANSWER", "{\"optionIndex\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.myAnswer").value(0));

        // İkinci cevap engellenmeli
        performAction(code, p1.token, "SUBMIT_ANSWER", "{\"optionIndex\":1}")
                .andExpect(status().isConflict());

        // P2 de yanıtlayınca tur biter ve doğru şık açılır
        performAction(code, p2.token, "SUBMIT_ANSWER", "{\"optionIndex\":1}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ROUND_END"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isNumber());

        // Sonraki turda cevap yeniden gizlenir
        performAction(code, p1.token, "NEXT_ROUND", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.phase").value("ACTIVE"))
                .andExpect(jsonPath("$.state.correctOptionIndex").isEmpty());
    }

    @Test
    void secretTraitorMasksLocationFromTraitorAndResolvesVoting() throws Exception {
        PlayerAuth p1 = createGuest("TraitorP1");
        PlayerAuth p2 = createGuest("TraitorP2");
        PlayerAuth p3 = createGuest("TraitorP3");
        List<PlayerAuth> allPlayers = List.of(p1, p2, p3);
        String code = startMatch("SECRET_TRAITOR", p1, List.of(p2, p3));

        PlayerAuth traitor = null;
        List<PlayerAuth> villagers = new ArrayList<>();
        String revealedVillagerLocation = null;

        // Anti-cheat: sadece köylüler gizli mekanı görmeli; hain ve traitorUserId gizli olmalı
        for (PlayerAuth player : allPlayers) {
            JsonNode view = fetchSession(code, player.token);
            JsonNode state = view.get("state");
            assertThat(state.get("step").asText()).isEqualTo("CLUES");
            assertThat(state.get("traitorUserId").isNull()).isTrue();

            String role = state.get("myRole").asText();
            if ("TRAITOR".equals(role)) {
                traitor = player;
                assertThat(state.get("secretLocation").isNull()).isTrue();
            } else {
                assertThat(role).isEqualTo("VILLAGER");
                villagers.add(player);
                String loc = state.get("secretLocation").asText();
                assertThat(loc).isNotBlank();
                if (revealedVillagerLocation == null) {
                    revealedVillagerLocation = loc;
                } else {
                    assertThat(loc).isEqualTo(revealedVillagerLocation);
                }
            }
        }

        assertThat(traitor).isNotNull();
        assertThat(villagers).hasSize(2);

        // İpucu aşaması: herkes 1 ipucu gönderince VOTING aşamasına geçer
        performAction(code, p1.token, "SUBMIT_CLUE", "{\"clue\":\"Güneşli bir manzara\"}")
                .andExpect(status().isOk());
        performAction(code, p2.token, "SUBMIT_CLUE", "{\"clue\":\"Dalga sesleri yakın\"}")
                .andExpect(status().isOk());
        performAction(code, p3.token, "SUBMIT_CLUE", "{\"clue\":\"Adada popüler bir yer\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.step").value("VOTING"));

        // Kendine oy verme reddedilmeli
        performAction(code, traitor.token, "CAST_VOTE", "{\"targetUserId\":" + traitor.userId + "}")
                .andExpect(status().isBadRequest());

        // Her iki köylü haine, hain ise ilk köylüye oy verir -> hain yakalanır ve oyun biter
        performAction(code, villagers.get(0).token, "CAST_VOTE", "{\"targetUserId\":" + traitor.userId + "}")
                .andExpect(status().isOk());
        performAction(code, villagers.get(1).token, "CAST_VOTE", "{\"targetUserId\":" + traitor.userId + "}")
                .andExpect(status().isOk());
        performAction(code, traitor.token, "CAST_VOTE", "{\"targetUserId\":" + villagers.get(0).userId + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("FINISHED"))
                .andExpect(jsonPath("$.state.step").value("REVEAL"))
                .andExpect(jsonPath("$.state.traitorCaught").value(true))
                .andExpect(jsonPath("$.state.traitorUserId").value(traitor.userId))
                .andExpect(jsonPath("$.state.eliminatedUserId").value(traitor.userId))
                .andExpect(jsonPath("$.state.secretLocation").value(revealedVillagerLocation));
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
