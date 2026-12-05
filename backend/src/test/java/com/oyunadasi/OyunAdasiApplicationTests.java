package com.oyunadasi;

import com.oyunadasi.entity.GameType;
import com.oyunadasi.repository.GameTypeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OyunAdasiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameTypeRepository gameTypeRepository;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("oyunadasi-backend"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void gamesCatalogReturnsActiveGames() throws Exception {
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

        mockMvc.perform(get("/api/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("XOX_ARENA"));
    }
}
