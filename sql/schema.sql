-- 보름달 DB 생성 SQL (초안, 설계 v0.8 + 2026-11-25 검토 반영)
-- [결정 대기] 표시는 파도김이 확정하면 바꿀 부분이다.
-- MySQL 8 이상, utf8mb4 (이모지 저장)

CREATE DATABASE IF NOT EXISTS boreumdal
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE boreumdal;

-- 읍면동 (SGIS addr/stage.json). 좌표는 UTM-K(EPSG:5179) 미터
CREATE TABLE regions (
  region_code   CHAR(8)      NOT NULL,             -- SGIS 코드 8자리 (행안부 코드와 다름)
  sido          VARCHAR(20)  NOT NULL,
  sigungu       VARCHAR(30)  NOT NULL,
  dong          VARCHAR(30)  NOT NULL,
  x_coor        DOUBLE       NOT NULL,
  y_coor        DOUBLE       NOT NULL,
  source        VARCHAR(50)  NOT NULL DEFAULT 'SGIS addr/stage',
  collected_at  DATETIME     NOT NULL,
  PRIMARY KEY (region_code)
);

-- 읍면동 인구 (SGIS stats/searchpopulation.json)
CREATE TABLE region_population (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  region_code   CHAR(8)      NOT NULL,
  population    INT          NOT NULL,
  base_date     SMALLINT     NOT NULL,             -- 기준연도 (예: 2024)
  source_name   VARCHAR(50)  NOT NULL DEFAULT 'SGIS 주민등록인구',
  collected_at  DATETIME     NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_pop_region_year (region_code, base_date),
  CONSTRAINT fk_pop_region FOREIGN KEY (region_code) REFERENCES regions (region_code)
);

-- 마음 지도용 행정구역 경계 (SGIS addr/stage.json pg_yn=1 → 점을 줄여 SVG 경로로, SgisBoundaryCollector)
CREATE TABLE region_shapes (
  code          VARCHAR(8)   NOT NULL,            -- SGIS 코드: 시도 2자리 / 시군구·일반구 5자리 / 읍면동 8자리
  level         TINYINT      NOT NULL,            -- 1 시도, 2 시군구·일반구, 3 읍면동
  parent_code   VARCHAR(8)   NULL,                -- 바로 위 단위 코드 (시도는 NULL)
  name          VARCHAR(50)  NOT NULL,
  center_x      DOUBLE       NOT NULL,            -- SGIS가 준 중심 좌표 (UTM-K 미터)
  center_y      DOUBLE       NOT NULL,
  point_count   INT          NOT NULL,            -- 줄인 뒤 점 개수
  svg_path      MEDIUMTEXT   NOT NULL,            -- "M x -y L ... Z" (UTM-K 미터, y 뒤집음)
  source        VARCHAR(50)  NOT NULL DEFAULT 'SGIS addr/stage pg_yn=1',
  collected_at  DATETIME     NOT NULL,
  PRIMARY KEY (code),
  KEY idx_shapes_level (level),
  KEY idx_shapes_parent (parent_code)
);

CREATE TABLE members (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  user_id       VARCHAR(30)  NOT NULL,
  password_hash CHAR(60)     NOT NULL,             -- jBCrypt 해시 길이 60
  nickname      VARCHAR(30)  NOT NULL,
  region_code   CHAR(8)      NULL,                 -- 내 동네 (가입 후 설정)
  region_updated_at DATETIME NULL,                 -- 동네를 정하거나 바꾼 시각. 이 시각 이전에 쓰인 글에만 응원 가능
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_members_user_id (user_id),
  CONSTRAINT fk_members_region FOREIGN KEY (region_code) REFERENCES regions (region_code)
);

CREATE TABLE posts (
  id                 BIGINT    NOT NULL AUTO_INCREMENT,
  member_id          BIGINT    NOT NULL,
  origin_region_code CHAR(8)   NOT NULL,
  content            VARCHAR(1000) NOT NULL,
  max_stage          TINYINT   NOT NULL DEFAULT 1,  -- 최고 도달 단계 (1 초승달 ~ 4 보름달)
  owner_seen_stage   TINYINT   NOT NULL DEFAULT 1,  -- 글쓴이가 보관함에서 마지막으로 확인한 최고 단계 (알림용)
  spread_blocked     BOOLEAN   NOT NULL DEFAULT FALSE,
  hidden             BOOLEAN   NOT NULL DEFAULT FALSE,
  -- 글 작성 시점 스냅샷: 단계별 범위의 잠재 응원자 수(작성자 제외, 작성 시각 전에 동네를 정한 회원)
  audience_1         INT       NOT NULL DEFAULT 0, -- 초승달 범위
  audience_2         INT       NOT NULL DEFAULT 0, -- 반달 범위 (누적)
  audience_3         INT       NOT NULL DEFAULT 0, -- 차오르는 달 범위 (누적)
  -- 다음 단계 진입 점수 = max(3, ⌈잠재 응원자 × 5%⌉). 규칙 숫자가 바뀌어도 이미 쓴 글은 이 값으로 계산
  entry_half         DOUBLE    NOT NULL,           -- 초승달 → 반달
  entry_gibbous      DOUBLE    NOT NULL,           -- 반달 → 차오르는 달
  entry_full         DOUBLE    NOT NULL,           -- 차오르는 달 → 보름달
  created_at         DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME  NULL,
  deleted_at         DATETIME  NULL,               -- [결정 대기] 논리 삭제
  PRIMARY KEY (id),
  INDEX idx_posts_created (created_at),
  CONSTRAINT fk_posts_member FOREIGN KEY (member_id) REFERENCES members (id),
  CONSTRAINT fk_posts_region FOREIGN KEY (origin_region_code) REFERENCES regions (region_code)
);

-- 글별 보이는 동 목록 (글 작성 시 계산해 저장). 동 하나당 한 줄.
-- [결정 대기] Claude 추천 구조. GPT 안은 (post_id, stage, region_code) 단계별 중복 저장.
-- 보름달(전국)은 저장하지 않는다.
CREATE TABLE post_reach (
  post_id               BIGINT   NOT NULL,
  region_code           CHAR(8)  NOT NULL,
  reach_stage           TINYINT  NOT NULL,         -- 이 동이 처음 보이게 되는 단계 (1~3)
  rank_no               INT      NOT NULL,         -- 거리순 순위 (1 = 작성 동)
  cumulative_population INT      NOT NULL,
  PRIMARY KEY (post_id, region_code),
  INDEX idx_reach_region (region_code, reach_stage, post_id),
  CONSTRAINT fk_reach_post FOREIGN KEY (post_id) REFERENCES posts (id),
  CONSTRAINT fk_reach_region FOREIGN KEY (region_code) REFERENCES regions (region_code)
);

CREATE TABLE cheers (
  id          BIGINT    NOT NULL AUTO_INCREMENT,
  post_id     BIGINT    NOT NULL,
  member_id   BIGINT    NOT NULL,
  created_at  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_cheers_once (post_id, member_id),
  INDEX idx_cheers_post_time (post_id, created_at),
  CONSTRAINT fk_cheers_post FOREIGN KEY (post_id) REFERENCES posts (id),
  CONSTRAINT fk_cheers_member FOREIGN KEY (member_id) REFERENCES members (id)
);

CREATE TABLE comments (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  post_id     BIGINT        NOT NULL,
  member_id   BIGINT        NOT NULL,
  content     VARCHAR(300)  NOT NULL,
  deleted     TINYINT(1)    NOT NULL DEFAULT 0,      -- 지워도 남겨 "이웃 N" 번호 유지
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_comments_post (post_id, id),
  CONSTRAINT fk_comments_post FOREIGN KEY (post_id) REFERENCES posts (id),
  CONSTRAINT fk_comments_member FOREIGN KEY (member_id) REFERENCES members (id)
);

CREATE TABLE reports (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  post_id      BIGINT       NOT NULL,
  reporter_id  BIGINT       NOT NULL,
  reason       VARCHAR(30)  NOT NULL,              -- [결정 대기] 사유 종류
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_reports_once (post_id, reporter_id),
  CONSTRAINT fk_reports_post FOREIGN KEY (post_id) REFERENCES posts (id),
  CONSTRAINT fk_reports_member FOREIGN KEY (reporter_id) REFERENCES members (id)
);
