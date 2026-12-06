-- 5 yeni OyunAdası çok oyunculu mini oyunu

INSERT INTO game_types (code, name, description, category, min_players, max_players, theme_color, is_active) VALUES
('BATTLESHIP', 'Amiral Battı: Ada Filosu', '6x6 ada denizinde korsan gemilerini koru, rakip filoyu isabetli atışlarla ilk sen batır!', 'Strateji', 2, 2, '#7DD3FC', TRUE),
('WORDLE_DUEL', 'Wordle Düellosu', 'Aynı 5 harfli gizli Türkçe kelimeyi yeşil ve sarı ipuçlarıyla rakiplerinden önce çöz!', 'Kelime', 2, 4, '#86EFAC', TRUE),
('EMOJI_GUESS', 'Emoji Bilmecesi', 'Emoji dizilerinden ünlü film, dizi ve masalları süre dolmadan herkesten önce tahmin et!', 'Eğlence', 2, 4, '#FDE047', TRUE),
('RPS_BLITZ', 'Blöf Taş-Kağıt-Makas', '5 turluk gizli Taş-Kağıt-Makas kapışmasında 2x blöf riskiyle puanını katla!', 'Blöf & Hız', 2, 4, '#F9A8D4', TRUE),
('HOT_POTATO', 'Bomba Patlamadan', 'Verilen 2 harfli heceyi içeren kelimeyi hızla yazıp bombayı pasla; elinde patlayan can kaybeder!', 'Parti & Hız', 2, 4, '#FCA5A5', TRUE);
