package com.oyunadasi.config;

import com.oyunadasi.entity.Achievement;
import com.oyunadasi.entity.GameType;
import com.oyunadasi.entity.QuizQuestion;
import com.oyunadasi.repository.AchievementRepository;
import com.oyunadasi.repository.GameTypeRepository;
import com.oyunadasi.repository.QuizQuestionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

@Configuration
@Profile("local")
public class LocalSeedConfig {

    @Bean
    CommandLineRunner seedLocalDatabase(
            GameTypeRepository gameTypeRepository,
            AchievementRepository achievementRepository,
            QuizQuestionRepository quizQuestionRepository
    ) {
        return args -> {
            if (gameTypeRepository.count() == 0) {
                gameTypeRepository.saveAll(List.of(
                        game("XOX_ARENA", "XOX Arena", "İki kişilik klasik strateji düellosu. Sıra tabanlı hamleler, anlık kazanan kontrolü ve hızlı rövanş!", "Strateji", 2, 2, "#9B7BFF"),
                        game("QUIZ_ARENA", "Bilgi Arenası", "Genel kültür ve eğlenceli kategorilerde süre sınırlı gerçek zamanlı bilgi yarışı.", "Bilgi", 2, 4, "#FFD97A"),
                        game("DRAW_AND_GUESS", "Çiz ve Tahmin Et", "Rastgele seçilen kelimeyi çizerek anlat, arkadaşların hızla tahmin edip puan toplasın!", "Yaratıcılık", 2, 4, "#FFB8C8"),
                        game("MEMORY_DUEL", "Hafıza Düellosu", "Kartları eşleştir, en az hamleyle en yüksek skoru topla ve hafızanı kanıtla.", "Hafıza", 2, 4, "#A7F3D0")
                ));
            }
            if (achievementRepository.count() == 0) {
                achievementRepository.saveAll(List.of(
                        achievement("FIRST_ISLAND_STEP", "Ada Kaşifi", "OyunAdası'ndaki ilk oyununu tamamla.", "compass", 50),
                        achievement("FIRST_VICTORY", "İlk Zafer", "Herhangi bir çok oyunculu oyunda birinci ol.", "trophy", 100),
                        achievement("SOCIAL_CAPTAIN", "Oda Kaptanı", "Arkadaşların için ilk oyun odasını oluştur.", "users", 75),
                        achievement("QUIZ_WHIZ", "Bilgi Ustası", "Bilgi Arenası'nda arka arkaya 5 soruyu doğru yanıtla.", "sparkles", 150)
                ));
            }
            if (quizQuestionRepository.count() == 0) {
                quizQuestionRepository.saveAll(List.of(
                        question("Genel Kültür", "EASY", "Türkiye'nin yüzölçümü bakımından en büyük ili hangisidir?", "[\"Ankara\",\"Konya\",\"Sivas\",\"Erzurum\"]", 1),
                        question("Bilim & Teknoloji", "MEDIUM", "HTTP protokolünde '404' durum kodu ne anlama gelir?", "[\"Sunucu Hatası\",\"Yetkisiz Erişim\",\"Bulunamadı\",\"Başarılı\"]", 2),
                        question("Coğrafya", "EASY", "Dünyanın en büyük okyanusu hangisidir?", "[\"Atlas Okyanusu\",\"Hint Okyanusu\",\"Pasifik Okyanusu\",\"Arktik Okyanusu\"]", 2),
                        question("Sanat & Kültür", "EASY", "Mona Lisa tablosunun ressamı kimdir?", "[\"Pablo Picasso\",\"Leonardo da Vinci\",\"Vincent van Gogh\",\"Salvador Dali\"]", 1),
                        question("Bilim & Teknoloji", "EASY", "Güneş sistemindeki en büyük gezegen hangisidir?", "[\"Mars\",\"Venüs\",\"Jüpiter\",\"Satürn\"]", 2),
                        question("Spor", "MEDIUM", "Bir basketbol takımında sahada aynı anda kaç oyuncu bulunur?", "[\"5\",\"6\",\"7\",\"11\"]", 0)
                ));
            }
        };
    }

    private GameType game(String code, String name, String desc, String cat, int min, int max, String color) {
        GameType g = new GameType();
        g.setCode(code);
        g.setName(name);
        g.setDescription(desc);
        g.setCategory(cat);
        g.setMinPlayers(min);
        g.setMaxPlayers(max);
        g.setThemeColor(color);
        g.setActive(true);
        return g;
    }

    private Achievement achievement(String code, String name, String desc, String icon, int points) {
        Achievement a = new Achievement();
        a.setCode(code);
        a.setName(name);
        a.setDescription(desc);
        a.setIcon(icon);
        a.setPointsReward(points);
        return a;
    }

    private QuizQuestion question(String cat, String diff, String text, String optionsJson, int correct) {
        QuizQuestion q = new QuizQuestion();
        q.setCategory(cat);
        q.setDifficulty(diff);
        q.setQuestionText(text);
        q.setOptionsJson(optionsJson);
        q.setCorrectOptionIndex(correct);
        return q;
    }
}
