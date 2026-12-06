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
import java.util.Set;
import java.util.stream.Collectors;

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
            List<GameType> seedGames = List.of(
                    game("XOX_ARENA", "XOX Arena", "İki kişilik klasik strateji düellosu. Sıra tabanlı hamleler, anlık kazanan kontrolü ve hızlı rövanş!", "Strateji", 2, 2, "#9B7BFF"),
                    game("QUIZ_ARENA", "Bilgi Arenası", "Genel kültür ve eğlenceli kategorilerde süre sınırlı gerçek zamanlı bilgi yarışı.", "Bilgi", 2, 4, "#FFD97A"),
                    game("DRAW_AND_GUESS", "Çiz ve Tahmin Et", "Rastgele seçilen kelimeyi çizerek anlat, arkadaşların hızla tahmin edip puan toplasın!", "Yaratıcılık", 2, 4, "#FFB8C8"),
                    game("MEMORY_DUEL", "Hafıza Düellosu", "Kartları eşleştir, en az hamleyle en yüksek skoru topla ve hafızanı kanıtla.", "Hafıza", 2, 4, "#A7F3D0"),
                    game("CONNECT_FOUR", "Dörtle Kazan", "Sırayla disklerini bırak; yatay, dikey veya çapraz olarak 4 diski ilk hizalayan kazanır!", "Strateji", 2, 2, "#93C5FD"),
                    game("LUDO", "Ludo (Kızma Birader)", "Zarı at, iki piyonunu 28 karelik ada parkurundan güvenle eve ulaştır ve rakiplerini başa gönder!", "Masa Oyunu", 2, 4, "#FFD97A"),
                    game("CARD_WAR", "Kart Savaşı", "Renk veya sayı eşleştir, PAS ve +2 aksiyon kartlarıyla elindeki kartları ilk sen bitir!", "Kart", 2, 4, "#FFB8C8"),
                    game("SNAKES_LADDERS", "Yılanlar ve Merdivenler", "Merdivenlerden hızla tırman, yılanlardan kaç ve 50. kareye ilk ulaşan şampiyon ol!", "Masa Oyunu", 2, 4, "#A7F3D0"),
                    game("DESCRIBE_IT", "Anlat Bakalım", "Yasaklı kelimeleri kullanmadan ipucu ver, arkadaşların gizli kelimeyi hızla tahmin etsin!", "Kelime", 2, 4, "#E2D6FF"),
                    game("REFLEX_DUEL", "Refleks Savaşı", "Yeşil ışık yanar yanmaz en hızlı sen bas, erken basma cezasına yakalanmadan 5 turu kazan!", "Hız", 2, 4, "#C4B5FD"),
                    game("WORD_CHAIN", "Kelime Zinciri", "Son harften yeni Türkçe kelime türet, zinciri koparmadan en yüksek puanı topla!", "Kelime", 2, 4, "#99F6E4"),
                    game("TRUTH_OR_DARE", "Doğruluk mu Cesaret mi?", "Doğruluk sorusunu yanıtla veya eğlenceli cesaret görevini tamamla, arkadaşlarından bonus oy topla!", "Parti", 2, 4, "#FBCFE8"),
                    game("GUESS_SONG", "Şarkıyı Bil", "Şarkı ipucu ve melodiden parçayı tanı, süre dolmadan doğru şıkkı seçip puanları kap!", "Müzik", 2, 4, "#BAE6FD"),
                    game("SECRET_TRAITOR", "Gizli Hain", "Aralarındaki gizli haini tek ipucuyla bul veya hain olarak gizli mekanı belli etmeden kaç!", "Sosyal Çıkarım", 3, 4, "#FCA5A5"),
                    game("BATTLESHIP", "Amiral Battı: Ada Filosu", "6x6 ada denizinde korsan gemilerini koru, rakip filoyu isabetli atışlarla ilk sen batır!", "Strateji", 2, 2, "#7DD3FC"),
                    game("WORDLE_DUEL", "Wordle Düellosu", "Aynı 5 harfli gizli Türkçe kelimeyi yeşil ve sarı ipuçlarıyla rakiplerinden önce çöz!", "Kelime", 2, 4, "#86EFAC"),
                    game("EMOJI_GUESS", "Emoji Bilmecesi", "Emoji dizilerinden ünlü film, dizi ve masalları süre dolmadan herkesten önce tahmin et!", "Eğlence", 2, 4, "#FDE047"),
                    game("RPS_BLITZ", "Blöf Taş-Kağıt-Makas", "5 turluk gizli Taş-Kağıt-Makas kapışmasında 2x blöf riskiyle puanını katla!", "Blöf & Hız", 2, 4, "#F9A8D4"),
                    game("HOT_POTATO", "Bomba Patlamadan", "Verilen 2 harfli heceyi içeren kelimeyi hızla yazıp bombayı pasla; elinde patlayan can kaybeder!", "Parti & Hız", 2, 4, "#FCA5A5")
            );
            for (GameType g : seedGames) {
                if (gameTypeRepository.findByCode(g.getCode()).isEmpty()) {
                    gameTypeRepository.save(g);
                }
            }
            if (achievementRepository.count() == 0) {
                achievementRepository.saveAll(List.of(
                        achievement("FIRST_ISLAND_STEP", "Ada Kaşifi", "OyunAdası'ndaki ilk oyununu tamamla.", "compass", 50),
                        achievement("FIRST_VICTORY", "İlk Zafer", "Herhangi bir çok oyunculu oyunda birinci ol.", "trophy", 100),
                        achievement("SOCIAL_CAPTAIN", "Oda Kaptanı", "Arkadaşların için ilk oyun odasını oluştur.", "users", 75),
                        achievement("QUIZ_WHIZ", "Bilgi Ustası", "Bilgi Arenası'nda arka arkaya 5 soruyu doğru yanıtla.", "sparkles", 150)
                ));
            }
            List<QuizQuestion> seedQuestions = List.of(
                    question("Genel Kültür", "EASY", "Türkiye'nin yüzölçümü bakımından en büyük ili hangisidir?", "[\"Ankara\",\"Konya\",\"Sivas\",\"Erzurum\"]", 1),
                    question("Bilim & Teknoloji", "MEDIUM", "HTTP protokolünde '404' durum kodu ne anlama gelir?", "[\"Sunucu Hatası\",\"Yetkisiz Erişim\",\"Bulunamadı\",\"Başarılı\"]", 2),
                    question("Coğrafya", "EASY", "Dünyanın en büyük okyanusu hangisidir?", "[\"Atlas Okyanusu\",\"Hint Okyanusu\",\"Pasifik Okyanusu\",\"Arktik Okyanusu\"]", 2),
                    question("Sanat & Kültür", "EASY", "Mona Lisa tablosunun ressamı kimdir?", "[\"Pablo Picasso\",\"Leonardo da Vinci\",\"Vincent van Gogh\",\"Salvador Dali\"]", 1),
                    question("Bilim & Teknoloji", "EASY", "Güneş sistemindeki en büyük gezegen hangisidir?", "[\"Mars\",\"Venüs\",\"Jüpiter\",\"Satürn\"]", 2),
                    question("Spor", "MEDIUM", "Bir basketbol takımında sahada aynı anda kaç oyuncu bulunur?", "[\"5\",\"6\",\"7\",\"11\"]", 0),
                    question("Tarih", "EASY", "İstanbul hangi yıl fethedilmiştir?", "[\"1071\",\"1299\",\"1453\",\"1923\"]", 2),
                    question("Bilim", "MEDIUM", "İnsan vücudundaki en büyük organ hangisidir?", "[\"Karaciğer\",\"Beyin\",\"Deri\",\"Akciğer\"]", 2),
                    question("Sinema", "MEDIUM", "Yeşilçam'ın unutulmaz \"Hababam Sınıfı\" film serisinin yönetmeni kimdir?", "[\"Ertem Eğilmez\",\"Atıf Yılmaz\",\"Yavuz Turgul\",\"Kartal Tibet\"]", 0),
                    question("Müzik", "EASY", "Klasik bir gitarda standart olarak kaç tel bulunur?", "[\"4\",\"5\",\"6\",\"8\"]", 2),
                    question("Coğrafya", "MEDIUM", "Türkiye'nin en yüksek dağı hangisidir?", "[\"Erciyes Dağı\",\"Uludağ\",\"Kaçkar Dağı\",\"Ağrı Dağı\"]", 3),
                    question("Spor", "EASY", "Modern Yaz Olimpiyat Oyunları kaç yılda bir düzenlenir?", "[\"2\",\"3\",\"4\",\"5\"]", 2)
            );
            Set<String> existingQuestionTexts = quizQuestionRepository.findAll().stream()
                    .map(QuizQuestion::getQuestionText)
                    .collect(Collectors.toSet());
            List<QuizQuestion> missingQuestions = seedQuestions.stream()
                    .filter(q -> !existingQuestionTexts.contains(q.getQuestionText()))
                    .toList();
            if (!missingQuestions.isEmpty()) {
                quizQuestionRepository.saveAll(missingQuestions);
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
