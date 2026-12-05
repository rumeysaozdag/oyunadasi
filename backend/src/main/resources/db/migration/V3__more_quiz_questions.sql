-- Bilgi Arenası için ek başlangıç soruları

INSERT INTO quiz_questions (category, difficulty, question_text, options_json, correct_option_index) VALUES
('Sanat & Kültür', 'EASY', 'Mona Lisa tablosunun ressamı kimdir?', '["Pablo Picasso","Leonardo da Vinci","Vincent van Gogh","Salvador Dali"]', 1),
('Bilim & Teknoloji', 'EASY', 'Güneş sistemindeki en büyük gezegen hangisidir?', '["Mars","Venüs","Jüpiter","Satürn"]', 2),
('Spor', 'MEDIUM', 'Bir basketbol takımında sahada aynı anda kaç oyuncu bulunur?', '["5","6","7","11"]', 0),
('Sinema & Müzik', 'EASY', 'Sekiz notadan oluşan müzik dizisine ne ad verilir?', '["Akor","Oktav","Ritim","Tempo"]', 1),
('Coğrafya', 'MEDIUM', 'Hangi nehir iki farklı kıtadan geçmez ama dünyanın en uzun nehirlerinden biri olarak Güney Amerika''dadır?', '["Nil","Amazon","Tuna","Volga"]', 1),
('Genel Kültür', 'MEDIUM', 'Satranç oyununda vezir kaç yöne hareket edebilir?', '["4","6","8","2"]', 2),
('Bilim & Teknoloji', 'HARD', 'Periyodik tabloda "Au" sembolü hangi elementi temsil eder?', '["Gümüş","Alüminyum","Altın","Argon"]', 2);
