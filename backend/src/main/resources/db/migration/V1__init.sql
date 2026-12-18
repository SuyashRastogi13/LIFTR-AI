-- LIFTR AI initial schema.
-- Flyway runs each V<n>__*.sql file once, in order, and records it in
-- flyway_schema_history. Never edit a migration that has already run:
-- add a new V<n+1> file instead.

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_profiles (
    id                   BIGSERIAL PRIMARY KEY,
    user_id              BIGINT       NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    age                  INT          NOT NULL CHECK (age BETWEEN 13 AND 100),
    height_cm            NUMERIC(5,1) NOT NULL CHECK (height_cm BETWEEN 100 AND 250),
    weight_kg            NUMERIC(5,1) NOT NULL CHECK (weight_kg BETWEEN 30 AND 300),
    sex                  VARCHAR(10)  NOT NULL,
    goal                 VARCHAR(30)  NOT NULL,
    activity_level       VARCHAR(30)  NOT NULL,
    experience           VARCHAR(20)  NOT NULL,
    workout_days         INT          NOT NULL CHECK (workout_days BETWEEN 1 AND 7),
    dietary_preference   VARCHAR(30),
    dietary_restrictions VARCHAR(500),
    calorie_target       INT,
    protein_target_g     INT,
    carbs_target_g       INT,
    fat_target_g         INT,
    water_goal_ml        INT          NOT NULL DEFAULT 2500 CHECK (water_goal_ml BETWEEN 500 AND 8000),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Shared food catalogue (not owned by a user). Values are per serving and are estimates.
CREATE TABLE foods (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(120) NOT NULL UNIQUE,
    serving_desc VARCHAR(60)  NOT NULL,
    calories     NUMERIC(6,1) NOT NULL,
    protein_g    NUMERIC(6,1) NOT NULL,
    carbs_g      NUMERIC(6,1) NOT NULL,
    fat_g        NUMERIC(6,1) NOT NULL
);
CREATE INDEX idx_foods_name_lower ON foods (LOWER(name));

-- Nutrition values are copied in at logging time, so later catalogue fixes don't rewrite history.
CREATE TABLE food_entries (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    food_id     BIGINT       REFERENCES foods (id) ON DELETE SET NULL,
    food_name   VARCHAR(120) NOT NULL,
    meal_type   VARCHAR(20)  NOT NULL,
    servings    NUMERIC(5,2) NOT NULL CHECK (servings > 0),
    calories    NUMERIC(7,1) NOT NULL CHECK (calories >= 0),
    protein_g   NUMERIC(6,1) NOT NULL CHECK (protein_g >= 0),
    carbs_g     NUMERIC(6,1) NOT NULL CHECK (carbs_g >= 0),
    fat_g       NUMERIC(6,1) NOT NULL CHECK (fat_g >= 0),
    consumed_at TIMESTAMPTZ  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_food_entries_user_time ON food_entries (user_id, consumed_at);

-- Shared exercise library.
CREATE TABLE exercises (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE,
    muscle_group VARCHAR(20)  NOT NULL,
    equipment    VARCHAR(30)  NOT NULL,
    description  VARCHAR(500)
);
CREATE INDEX idx_exercises_muscle_group ON exercises (muscle_group);

CREATE TABLE workout_plans (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(100) NOT NULL,
    source      VARCHAR(20)  NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT FALSE,
    description VARCHAR(1000),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_workout_plans_user ON workout_plans (user_id);

CREATE TABLE plan_exercises (
    id               BIGSERIAL PRIMARY KEY,
    plan_id          BIGINT      NOT NULL REFERENCES workout_plans (id) ON DELETE CASCADE,
    day_of_week      VARCHAR(10) NOT NULL,
    exercise_id      BIGINT      NOT NULL REFERENCES exercises (id),
    position         INT         NOT NULL,
    sets             INT         NOT NULL CHECK (sets BETWEEN 1 AND 10),
    reps             VARCHAR(10) NOT NULL,
    target_weight_kg NUMERIC(6,2) CHECK (target_weight_kg >= 0),
    rest_seconds     INT CHECK (rest_seconds BETWEEN 15 AND 600)
);
CREATE INDEX idx_plan_exercises_plan ON plan_exercises (plan_id);

CREATE TABLE workouts (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plan_id      BIGINT       REFERENCES workout_plans (id) ON DELETE SET NULL,
    name         VARCHAR(100) NOT NULL,
    workout_date DATE         NOT NULL,
    duration_min INT CHECK (duration_min BETWEEN 1 AND 600),
    notes        VARCHAR(1000),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_workouts_user_date ON workouts (user_id, workout_date);

CREATE TABLE workout_exercises (
    id          BIGSERIAL PRIMARY KEY,
    workout_id  BIGINT NOT NULL REFERENCES workouts (id) ON DELETE CASCADE,
    exercise_id BIGINT NOT NULL REFERENCES exercises (id),
    position    INT    NOT NULL,
    sets        INT    NOT NULL CHECK (sets BETWEEN 1 AND 20),
    reps        INT    NOT NULL CHECK (reps BETWEEN 1 AND 100),
    weight_kg   NUMERIC(6,2) CHECK (weight_kg >= 0),
    notes       VARCHAR(500)
);
CREATE INDEX idx_workout_exercises_workout ON workout_exercises (workout_id);
CREATE INDEX idx_workout_exercises_exercise ON workout_exercises (exercise_id);

CREATE TABLE water_entries (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    amount_ml   INT         NOT NULL CHECK (amount_ml BETWEEN 1 AND 5000),
    consumed_at TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_water_entries_user_time ON water_entries (user_id, consumed_at);

CREATE TABLE progress_entries (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date   DATE         NOT NULL,
    weight_kg    NUMERIC(5,1) NOT NULL CHECK (weight_kg BETWEEN 30 AND 300),
    waist_cm     NUMERIC(5,1) CHECK (waist_cm > 0),
    chest_cm     NUMERIC(5,1) CHECK (chest_cm > 0),
    arm_cm       NUMERIC(5,1) CHECK (arm_cm > 0),
    hip_cm       NUMERIC(5,1) CHECK (hip_cm > 0),
    body_fat_pct NUMERIC(4,1) CHECK (body_fat_pct BETWEEN 2 AND 70),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (user_id, entry_date)
);
