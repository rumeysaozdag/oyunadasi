-- OyunAdası PostgreSQL Temel Veritabanı Şeması (Aşama 1)

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) UNIQUE,
    username        VARCHAR(40)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255),
    avatar_id       VARCHAR(64)  NOT NULL DEFAULT 'palm-turtle',
    is_guest        BOOLEAN      NOT NULL DEFAULT FALSE,
    total_score     INTEGER      NOT NULL DEFAULT 0,
    games_played    INTEGER      NOT NULL DEFAULT 0,
    games_won       INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE game_types (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50)  NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    description     TEXT         NOT NULL,
    category        VARCHAR(50)  NOT NULL,
    min_players     INTEGER      NOT NULL,
    max_players     INTEGER      NOT NULL,
    theme_color     VARCHAR(20)  NOT NULL DEFAULT '#FFB8C8',
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE game_matches (
    id              BIGSERIAL PRIMARY KEY,
    room_code       VARCHAR(16)  NOT NULL,
    game_type_id    BIGINT       NOT NULL REFERENCES game_types(id),
    host_user_id    BIGINT       REFERENCES users(id),
    status          VARCHAR(30)  NOT NULL DEFAULT 'WAITING',
    started_at      TIMESTAMPTZ,
    ended_at        TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_game_matches_room_code ON game_matches(room_code);
CREATE INDEX idx_game_matches_status ON game_matches(status);

CREATE TABLE match_participants (
    id              BIGSERIAL PRIMARY KEY,
    match_id        BIGINT       NOT NULL REFERENCES game_matches(id) ON DELETE CASCADE,
    user_id         BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    score           INTEGER      NOT NULL DEFAULT 0,
    placement       INTEGER,
    is_winner       BOOLEAN      NOT NULL DEFAULT FALSE,
    joined_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (match_id, user_id)
);

CREATE INDEX idx_match_participants_user_id ON match_participants(user_id);

CREATE TABLE achievements (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(60)  NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    description     TEXT         NOT NULL,
    icon            VARCHAR(40)  NOT NULL DEFAULT 'trophy',
    points_reward   INTEGER      NOT NULL DEFAULT 50
);

CREATE TABLE user_achievements (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    achievement_id  BIGINT       NOT NULL REFERENCES achievements(id) ON DELETE CASCADE,
    unlocked_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, achievement_id)
);

CREATE TABLE quiz_questions (
    id                   BIGSERIAL PRIMARY KEY,
    category             VARCHAR(60)  NOT NULL,
    difficulty           VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    question_text        TEXT         NOT NULL,
    options_json         TEXT         NOT NULL,
    correct_option_index INTEGER      NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_quiz_questions_category ON quiz_questions(category);

CREATE TABLE friendships (
    id              BIGSERIAL PRIMARY KEY,
    requester_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    addressee_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (requester_id, addressee_id)
);
