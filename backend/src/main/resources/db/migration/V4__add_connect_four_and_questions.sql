-- Dörtle Kazan oyunu ve ek Bilgi Arenası soruları

INSERT INTO game_types (code, name, description, category, min_players, max_players, theme_color, is_active) VALUES
('CONNECT_FOUR', 'Dörtle Kazan', 'Sırayla disklerini bırak; yatay, dikey veya çapraz olarak 4 diski ilk hizalayan kazanır!', 'Strateji', 2, 2, '#93C5FD', TRUE);

INSERT INTO quiz_questions (category, difficulty, question_text, options_json, correct_option_index) VALUES
('Tarih', 'EASY', 'İstanbul hangi yıl fethedilmiştir?', '["1071","1299","1453","1923"]', 2),
('Bilim', 'MEDIUM', 'İnsan vücudundaki en büyük organ hangisidir?', '["Karaciğer","Beyin","Deri","Akciğer"]', 2),
('Sinema', 'MEDIUM', 'Yeşilçam''ın unutulmaz "Hababam Sınıfı" film serisinin yönetmeni kimdir?', '["Ertem Eğilmez","Atıf Yılmaz","Yavuz Turgul","Kartal Tibet"]', 0),
('Müzik', 'EASY', 'Klasik bir gitarda standart olarak kaç tel bulunur?', '["4","5","6","8"]', 2),
('Coğrafya', 'MEDIUM', 'Türkiye''nin en yüksek dağı hangisidir?', '["Erciyes Dağı","Uludağ","Kaçkar Dağı","Ağrı Dağı"]', 3),
('Spor', 'EASY', 'Modern Yaz Olimpiyat Oyunları kaç yılda bir düzenlenir?', '["2","3","4","5"]', 2);
