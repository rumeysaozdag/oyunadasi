-- 9 yeni OyunAdası çok oyunculu mini oyunu

INSERT INTO game_types (code, name, description, category, min_players, max_players, theme_color, is_active) VALUES
('LUDO', 'Ludo (Kızma Birader)', 'Zarı at, iki piyonunu 28 karelik ada parkurundan güvenle eve ulaştır ve rakiplerini başa gönder!', 'Masa Oyunu', 2, 4, '#FFD97A', TRUE),
('CARD_WAR', 'Kart Savaşı', 'Renk veya sayı eşleştir, PAS ve +2 aksiyon kartlarıyla elindeki kartları ilk sen bitir!', 'Kart', 2, 4, '#FFB8C8', TRUE),
('SNAKES_LADDERS', 'Yılanlar ve Merdivenler', 'Merdivenlerden hızla tırman, yılanlardan kaç ve 50. kareye ilk ulaşan şampiyon ol!', 'Masa Oyunu', 2, 4, '#A7F3D0', TRUE),
('DESCRIBE_IT', 'Anlat Bakalım', 'Yasaklı kelimeleri kullanmadan ipucu ver, arkadaşların gizli kelimeyi hızla tahmin etsin!', 'Kelime', 2, 4, '#E2D6FF', TRUE),
('REFLEX_DUEL', 'Refleks Savaşı', 'Yeşil ışık yanar yanmaz en hızlı sen bas, erken basma cezasına yakalanmadan 5 turu kazan!', 'Hız', 2, 4, '#C4B5FD', TRUE),
('WORD_CHAIN', 'Kelime Zinciri', 'Son harften yeni Türkçe kelime türet, zinciri koparmadan en yüksek puanı topla!', 'Kelime', 2, 4, '#99F6E4', TRUE),
('TRUTH_OR_DARE', 'Doğruluk mu Cesaret mi?', 'Doğruluk sorusunu yanıtla veya eğlenceli cesaret görevini tamamla, arkadaşlarından bonus oy topla!', 'Parti', 2, 4, '#FBCFE8', TRUE),
('GUESS_SONG', 'Şarkıyı Bil', 'Şarkı ipucu ve melodiden parçayı tanı, süre dolmadan doğru şıkkı seçip puanları kap!', 'Müzik', 2, 4, '#BAE6FD', TRUE),
('SECRET_TRAITOR', 'Gizli Hain', 'Aralarındaki gizli haini tek ipucuyla bul veya hain olarak gizli mekanı belli etmeden kaç!', 'Sosyal Çıkarım', 3, 4, '#FCA5A5', TRUE);
