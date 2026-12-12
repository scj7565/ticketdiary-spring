-- V1: 초기 스키마
-- PK는 BIGINT + 시퀀스. INCREMENT BY 50은 JPA allocationSize(50)와 반드시 같아야 한다 (D2).
-- enum은 VARCHAR + CHECK로 저장한다 (@Enumerated(STRING)과 매핑).
-- 연쇄 삭제는 JPA cascade가 아니라 DB의 ON DELETE CASCADE로 처리한다.

CREATE SEQUENCE users_seq         START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE refresh_tokens_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE concerts_seq      START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE tickets_seq       START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE notifications_seq START WITH 1 INCREMENT BY 50;

-- ---------------------------------------------------------------- users
CREATE TABLE users (
    id                 BIGINT       PRIMARY KEY,
    kakao_id           BIGINT       UNIQUE,
    guest_token_hash   VARCHAR(64)  UNIQUE,          -- sha256(device_id)
    role               VARCHAR(10)  NOT NULL,
    nickname           VARCHAR(100),
    profile_image_url  VARCHAR(500),
    fcm_token          VARCHAR(500),
    notify_delivery    BOOLEAN      NOT NULL DEFAULT TRUE,
    notify_day_before  BOOLEAN      NOT NULL DEFAULT TRUE,
    notify_concert_day BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_role CHECK (role IN ('GUEST', 'KAKAO')),
    -- GUEST는 guest_token_hash, KAKAO는 kakao_id가 반드시 있어야 한다
    CONSTRAINT ck_users_identity CHECK (
        (role = 'GUEST' AND guest_token_hash IS NOT NULL)
        OR (role = 'KAKAO' AND kakao_id IS NOT NULL)
    )
);

-- ------------------------------------------------------- refresh_tokens
CREATE TABLE refresh_tokens (
    id          BIGINT       PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64)  NOT NULL UNIQUE,        -- sha256(불투명 토큰)
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);

-- -------------------------------------------------------------- concerts
CREATE TABLE concerts (
    id               BIGINT        PRIMARY KEY,
    kopis_id         VARCHAR(50)   NOT NULL UNIQUE,
    name             VARCHAR(255)  NOT NULL,
    venue            VARCHAR(255),
    start_date       DATE          NOT NULL,
    end_date         DATE          NOT NULL,
    start_time       TIME,
    event_type       VARCHAR(10)   NOT NULL DEFAULT 'UNKNOWN',
    poster_url       VARCHAR(500),
    genre            VARCHAR(50),
    kopis_state      VARCHAR(20),
    detail_synced_at TIMESTAMPTZ,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_concerts_event_type CHECK (event_type IN ('SOLO', 'FESTIVAL', 'UNKNOWN')),
    CONSTRAINT ck_concerts_dates CHECK (end_date >= start_date)
);
-- 공연명/아티스트명 LIKE 검색 인덱스는 일부러 만들지 않는다. (#28에서 pg_trgm GIN으로 개선, 전후 비교용)

-- ------------------------------------------------------ concert_artists
CREATE TABLE concert_artists (
    concert_id   BIGINT        NOT NULL REFERENCES concerts (id) ON DELETE CASCADE,
    position     INTEGER       NOT NULL,
    artist_name  VARCHAR(255)  NOT NULL,
    PRIMARY KEY (concert_id, position)
);

-- --------------------------------------------------------------- tickets
CREATE TABLE tickets (
    id                BIGINT        PRIMARY KEY,
    user_id           BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    concert_id        BIGINT        NOT NULL REFERENCES concerts (id),  -- 티켓이 있는 공연은 삭제 불가
    status            VARCHAR(20)   NOT NULL,
    attended_date     DATE,
    is_first_day      BOOLEAN,
    is_last_day       BOOLEAN,
    first_last_manual BOOLEAN       NOT NULL DEFAULT FALSE,
    delivery_date     DATE,
    seat_type         VARCHAR(100),
    price             INTEGER,
    start_time        TIME,
    ticketing_site    VARCHAR(100),
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_tickets_status CHECK (status IN ('BEFORE_DELIVERY', 'BEFORE_CONCERT', 'AFTER_CONCERT')),
    CONSTRAINT ck_tickets_price CHECK (price IS NULL OR price >= 0),
    -- attended_date가 NULL이어도 같은 공연 중복 등록을 막는다 (PostgreSQL 15+)
    CONSTRAINT uq_tickets_user_concert_date
        UNIQUE NULLS NOT DISTINCT (user_id, concert_id, attended_date)
);
-- user_id가 선두인 위 유니크 인덱스가 user_id 조회를 커버한다. FK 컬럼 concert_id만 따로 만든다.
CREATE INDEX idx_tickets_concert_id ON tickets (concert_id);

-- --------------------------------------------------------- notifications
CREATE TABLE notifications (
    id            BIGINT        PRIMARY KEY,
    user_id       BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    ticket_id     BIGINT        NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    type          VARCHAR(20)   NOT NULL,
    title         VARCHAR(255)  NOT NULL,
    body          VARCHAR(1000) NOT NULL,
    scheduled_at  TIMESTAMPTZ   NOT NULL,
    status        VARCHAR(10)   NOT NULL DEFAULT 'PENDING',
    sent_at       TIMESTAMPTZ,
    read_at       TIMESTAMPTZ,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_notifications_type CHECK (type IN ('DELIVERY_DAY', 'DAY_BEFORE', 'CONCERT_DAY')),
    CONSTRAINT ck_notifications_status CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'SKIPPED')),
    -- 티켓당 알림 종류별 1건: 중복 생성 방지
    CONSTRAINT uq_notifications_ticket_type UNIQUE (ticket_id, type)
);
CREATE INDEX idx_notifications_user_id ON notifications (user_id);
-- 1분 주기 발송 쿼리는 PENDING만 본다. 발송 완료 행이 쌓여도 인덱스는 작게 유지된다.
CREATE INDEX idx_notifications_pending ON notifications (scheduled_at) WHERE status = 'PENDING';

-- --------------------------------------------------------------- shedlock
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at  TIMESTAMP(3) NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
