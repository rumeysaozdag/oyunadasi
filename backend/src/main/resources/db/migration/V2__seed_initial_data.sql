-- İlk sürüm oyunları, başarı rozetleri ve örnek bilgi soruları

INSERT INTO game_types (code, name, description, category, min_players, max_players, theme_color, is_active) VALUES
('XOX_ARENA', 'XOX Arena', 'İki kişilik klasik strateji düellosu. Sıra tabanlı hamleler, anlık kazanan kontrolü ve hızlı rövanş!', 'Strateji', 2, 2, '#9B7BFF', TRUE),
('QUIZ_ARENA', 'Bilgi Arenası', 'Genel kültür ve eğlenceli kategorilerde süre sınırlı gerçek zamanlı bilgi yarışı.', 'Bilgi', 2, 4, '#FFD97A', TRUE),
('DRAW_AND_GUESS', 'Çiz ve Tahmin Et', 'Rastgele seçilen kelimeyi çizerek anlat, arkadaşların hızla tahmin edip puan toplasın!', 'Yaratıcılık', 2, 4, '#FFB8C8', TRUE),
('MEMORY_DUEL', 'Hafıza Düellosu', 'Kartları eşleştir, en az hamleyle en yüksek skoru topla ve hafızanı kanıtla.', 'Hafıza', 2, 4, '#A7F3D0', TRUE);

INSERT INTO achievements (code, name, description, icon, points_reward) VALUES
('FIRST_ISLAND_STEP', 'Ada Kaşifi', 'OyunAdası''ndaki ilk oyununu tamamla.', 'compass', 50),
('FIRST_VICTORY', 'İlk Zafer', 'Herhangi bir çok oyunculu oyunda birinci ol.', 'trophy', 100),
('SOCIAL_CAPTAIN', 'Oda Kaptanı', 'Arkadaşların için ilk oyun odasını oluştur.', 'users', 75),
('QUIZ_WHIZ', 'Bilgi Ustası', 'Bilgi Arenası''nda arka arkaya 5 soruyu doğru yanıtla.', 'sparkles', 150);

INSERT INTO quiz_questions (category, difficulty, question_text, options_json, correct_option_index) VALUES
('Genel Kültür', 'EASY', 'Türkiye''nin yüzölçümü bakımından en büyük ili hangisidir?', '["Ankara","Konya","Sivas","Erzurum"]', 1),
('Bilim & Teknoloji', 'MEDIUM', 'HTTP protokolünde "404" durum kodu ne anlama gelir?', '["Sunucu Hatası","Yetkisiz Erişim","Bulunamadı","Başarılı"]', 2),
('Coğrafya', 'EASY', 'Dünyanın en büyük okyanusu hangisidir?', '["Atlas Okyanusu","Hint Okyanusu","Pasifik Okyanusu","Arktik Okyanusu"]', 2);
