package com.oyunadasi.controller;

import com.oyunadasi.entity.GameType;
import com.oyunadasi.repository.GameTypeRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameCatalogController {

    private final GameTypeRepository gameTypeRepository;

    public GameCatalogController(GameTypeRepository gameTypeRepository) {
        this.gameTypeRepository = gameTypeRepository;
    }

    @GetMapping
    public List<GameTypeDto> listGames() {
        return gameTypeRepository.findByActiveTrueOrderByIdAsc()
                .stream()
                .map(GameTypeDto::from)
                .toList();
    }

    public record GameTypeDto(
            Long id,
            String code,
            String name,
            String description,
            String category,
            int minPlayers,
            int maxPlayers,
            String themeColor
    ) {
        static GameTypeDto from(GameType entity) {
            return new GameTypeDto(
                    entity.getId(),
                    entity.getCode(),
                    entity.getName(),
                    entity.getDescription(),
                    entity.getCategory(),
                    entity.getMinPlayers(),
                    entity.getMaxPlayers(),
                    entity.getThemeColor()
            );
        }
    }
}
