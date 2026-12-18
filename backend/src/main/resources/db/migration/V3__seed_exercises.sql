-- Basic exercise library across the 8 muscle groups.

INSERT INTO exercises (name, muscle_group, equipment, description) VALUES
-- Chest
('Barbell bench press',        'CHEST', 'BARBELL',    'Lie on a flat bench, lower the bar to mid-chest, press up.'),
('Incline dumbbell press',     'CHEST', 'DUMBBELL',   'Press dumbbells from upper chest on a 30-45 degree bench.'),
('Push-up',                    'CHEST', 'BODYWEIGHT', 'Body straight, lower chest to the floor, push back up.'),
('Cable fly',                  'CHEST', 'CABLE',      'Bring handles together in a wide arc, slight bend in the elbows.'),
('Machine chest press',        'CHEST', 'MACHINE',    'Seated press on a guided machine.'),
('Dumbbell bench press',       'CHEST', 'DUMBBELL',   'Flat bench press with a dumbbell in each hand.'),

-- Back
('Deadlift',                   'BACK', 'BARBELL',    'Hinge at the hips, keep the back neutral, stand up with the bar.'),
('Pull-up',                    'BACK', 'BODYWEIGHT', 'Hang from a bar, pull until the chin passes the bar.'),
('Lat pulldown',               'BACK', 'CABLE',      'Pull the bar to the upper chest, elbows down and back.'),
('Barbell row',                'BACK', 'BARBELL',    'Hinge forward, pull the bar to the lower ribs.'),
('Seated cable row',           'BACK', 'CABLE',      'Pull the handle to the stomach, squeeze shoulder blades.'),
('One-arm dumbbell row',       'BACK', 'DUMBBELL',   'Support on a bench, row the dumbbell to the hip.'),

-- Shoulders
('Overhead press',             'SHOULDERS', 'BARBELL',  'Press the bar from shoulders to overhead, standing.'),
('Dumbbell shoulder press',    'SHOULDERS', 'DUMBBELL', 'Seated or standing, press dumbbells overhead.'),
('Lateral raise',              'SHOULDERS', 'DUMBBELL', 'Raise dumbbells out to the sides to shoulder height.'),
('Face pull',                  'SHOULDERS', 'CABLE',    'Pull a rope toward the face, elbows high.'),
('Rear delt fly',              'SHOULDERS', 'DUMBBELL', 'Bent over, raise dumbbells out to the sides.'),

-- Biceps
('Barbell curl',               'BICEPS', 'BARBELL',  'Curl the bar up without swinging the body.'),
('Dumbbell curl',              'BICEPS', 'DUMBBELL', 'Curl dumbbells, palms up.'),
('Hammer curl',                'BICEPS', 'DUMBBELL', 'Curl dumbbells with palms facing each other.'),
('Cable curl',                 'BICEPS', 'CABLE',    'Curl a cable bar or handle with constant tension.'),

-- Triceps
('Triceps pushdown',           'TRICEPS', 'CABLE',      'Push the cable bar or rope down, elbows fixed at the sides.'),
('Overhead triceps extension', 'TRICEPS', 'DUMBBELL',   'Lower a dumbbell behind the head, extend up.'),
('Close-grip bench press',     'TRICEPS', 'BARBELL',    'Bench press with hands shoulder-width apart.'),
('Bench dip',                  'TRICEPS', 'BODYWEIGHT', 'Hands on a bench behind you, lower and press up.'),

-- Legs
('Barbell back squat',         'LEGS', 'BARBELL',    'Bar on upper back, squat to at least parallel, stand up.'),
('Goblet squat',               'LEGS', 'DUMBBELL',   'Hold a dumbbell at the chest and squat.'),
('Leg press',                  'LEGS', 'MACHINE',    'Press the platform away, do not lock the knees.'),
('Romanian deadlift',          'LEGS', 'BARBELL',    'Hinge with soft knees to stretch the hamstrings.'),
('Walking lunge',              'LEGS', 'DUMBBELL',   'Step forward into a lunge, alternate legs.'),
('Leg curl',                   'LEGS', 'MACHINE',    'Curl the pad toward the glutes.'),
('Leg extension',              'LEGS', 'MACHINE',    'Extend the knees against the pad.'),
('Standing calf raise',        'LEGS', 'MACHINE',    'Rise onto the toes, lower slowly.'),
('Bodyweight squat',           'LEGS', 'BODYWEIGHT', 'Squat with no weight, arms forward for balance.'),

-- Core
('Plank',                      'CORE', 'BODYWEIGHT', 'Hold a straight line from head to heels on the forearms.'),
('Hanging leg raise',          'CORE', 'BODYWEIGHT', 'Hang from a bar, raise legs without swinging.'),
('Cable crunch',               'CORE', 'CABLE',      'Kneel and crunch down against the cable.'),
('Russian twist',              'CORE', 'BODYWEIGHT', 'Seated, lean back and rotate side to side.'),
('Dead bug',                   'CORE', 'BODYWEIGHT', 'On your back, extend opposite arm and leg, keep the low back down.'),

-- Cardio
('Treadmill run',              'CARDIO', 'MACHINE',    'Running at a steady or interval pace.'),
('Brisk walk',                 'CARDIO', 'NONE',       'Walking at a pace that raises the heart rate.'),
('Cycling',                    'CARDIO', 'MACHINE',    'Stationary bike or outdoor cycling.'),
('Rowing machine',             'CARDIO', 'MACHINE',    'Drive with legs, then pull with arms.'),
('Jump rope',                  'CARDIO', 'NONE',       'Skip rope at a steady rhythm.'),
('Burpee',                     'CARDIO', 'BODYWEIGHT', 'Squat, kick back to a plank, return and jump.');
