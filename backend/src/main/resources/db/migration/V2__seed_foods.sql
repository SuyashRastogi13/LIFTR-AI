-- Sample food catalogue for the MVP.
-- Values are rounded per-serving ESTIMATES based on typical figures from
-- USDA FoodData Central (fdc.nal.usda.gov) and the Indian Food Composition
-- Tables (IFCT 2017). Real values vary by brand, recipe and portion; the app
-- labels them as estimates and lets users edit what they log.

INSERT INTO foods (name, serving_desc, calories, protein_g, carbs_g, fat_g) VALUES
-- Grains and breads
('White rice, cooked',          '1 cup (160 g)',        205, 4.3, 45.0, 0.4),
('Brown rice, cooked',          '1 cup (195 g)',        218, 4.5, 45.8, 1.6),
('Roti / chapati (whole wheat)', '1 medium (40 g)',     120, 3.1, 18.0, 3.7),
('Plain paratha',               '1 medium (80 g)',      260, 5.0, 36.0, 10.0),
('Oats, dry',                   '1/2 cup (40 g)',       150, 5.0, 27.0, 2.5),
('Whole wheat bread',           '1 slice (32 g)',        80, 4.0, 14.0, 1.1),
('White bread',                 '1 slice (25 g)',        67, 2.0, 12.7, 0.8),
('Poha, cooked',                '1 cup (160 g)',        250, 4.5, 40.0, 7.5),
('Idli',                        '1 piece (40 g)',        58, 2.0, 12.0, 0.2),
('Plain dosa',                  '1 medium (85 g)',      170, 4.0, 28.0, 4.5),
('Pasta, cooked',               '1 cup (140 g)',        220, 8.1, 43.0, 1.3),
('Sweet potato, boiled',        '1 medium (150 g)',     130, 2.4, 30.0, 0.2),
('Potato, boiled',              '1 medium (170 g)',     147, 3.2, 34.0, 0.2),

-- Proteins
('Chicken breast, cooked',      '100 g',                165, 31.0, 0.0, 3.6),
('Egg, whole, boiled',          '1 large (50 g)',        78, 6.3, 0.6, 5.3),
('Egg white, boiled',           '1 large (33 g)',        17, 3.6, 0.2, 0.1),
('Paneer',                      '100 g',                265, 18.3, 1.2, 20.8),
('Tofu, firm',                  '100 g',                144, 17.3, 2.8, 8.7),
('Fish (rohu / white fish), cooked', '100 g',           130, 22.0, 0.0, 4.0),
('Tuna, canned in water',       '100 g',                116, 25.5, 0.0, 0.8),
('Mutton curry',                '1 cup (200 g)',        420, 32.0, 8.0, 28.0),
('Whey protein powder',         '1 scoop (30 g)',       120, 24.0, 3.0, 1.5),

-- Legumes and Indian dishes
('Dal (toor / moong), cooked',  '1 cup (200 g)',        200, 12.0, 30.0, 3.5),
('Rajma curry',                 '1 cup (200 g)',        240, 12.0, 34.0, 6.0),
('Chole (chickpea curry)',      '1 cup (200 g)',        270, 12.0, 38.0, 8.0),
('Chickpeas, boiled',           '1 cup (165 g)',        270, 14.5, 45.0, 4.2),
('Sprouts salad (moong)',       '1 cup (100 g)',        100, 7.0, 16.0, 0.5),
('Palak paneer',                '1 cup (200 g)',        320, 14.0, 10.0, 25.0),
('Vegetable sabzi (mixed)',     '1 cup (150 g)',        150, 3.5, 15.0, 8.5),
('Chicken curry',               '1 cup (200 g)',        330, 30.0, 8.0, 20.0),
('Vegetable biryani',           '1 cup (200 g)',        320, 7.0, 50.0, 10.0),
('Chicken biryani',             '1 cup (200 g)',        360, 18.0, 45.0, 12.0),
('Upma',                        '1 cup (200 g)',        250, 6.0, 38.0, 8.0),
('Samosa',                      '1 piece (60 g)',       260, 4.0, 24.0, 17.0),

-- Dairy
('Milk, toned',                 '1 cup (240 ml)',       140, 7.5, 11.5, 7.0),
('Milk, skimmed',               '1 cup (240 ml)',        83, 8.3, 12.2, 0.2),
('Curd / plain yogurt',         '1 cup (245 g)',        150, 8.5, 11.4, 8.0),
('Greek yogurt, plain non-fat', '170 g',                100, 17.3, 6.1, 0.7),
('Cheddar cheese',              '1 slice (28 g)',       113, 7.0, 0.4, 9.3),

-- Fruit
('Banana',                      '1 medium (118 g)',     105, 1.3, 27.0, 0.4),
('Apple',                       '1 medium (182 g)',      95, 0.5, 25.0, 0.3),
('Orange',                      '1 medium (131 g)',      62, 1.2, 15.4, 0.2),
('Mango',                       '1 cup sliced (165 g)', 99, 1.4, 24.7, 0.6),
('Papaya',                      '1 cup (145 g)',         62, 0.7, 15.7, 0.4),

-- Vegetables
('Broccoli, boiled',            '1 cup (156 g)',         55, 3.7, 11.2, 0.6),
('Spinach, raw',                '1 cup (30 g)',           7, 0.9, 1.1, 0.1),
('Mixed green salad',           '1 bowl (100 g)',        20, 1.2, 3.5, 0.2),

-- Nuts, fats, snacks
('Almonds',                     '28 g (about 23)',      164, 6.0, 6.1, 14.2),
('Peanuts, roasted',            '28 g',                 166, 6.7, 6.0, 14.1),
('Peanut butter',               '2 tbsp (32 g)',        190, 7.0, 8.0, 16.0),
('Ghee',                        '1 tsp (5 g)',           45, 0.0, 0.0, 5.0),
('Olive oil',                   '1 tbsp (14 g)',        119, 0.0, 0.0, 13.5),
('Dark chocolate (70%)',        '20 g',                 120, 1.6, 9.0, 8.5),
('Potato chips',                '28 g',                 150, 2.0, 15.0, 10.0),

-- Drinks
('Masala chai with milk and sugar', '1 cup (150 ml)',    90, 2.5, 13.0, 3.0),
('Black coffee',                '1 cup (240 ml)',         2, 0.3, 0.0, 0.0),
('Orange juice',                '1 cup (240 ml)',       112, 1.7, 26.0, 0.5),
('Cola',                        '1 can (330 ml)',       139, 0.0, 35.0, 0.0);
