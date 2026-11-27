-- 2026-11-27 응원 기준 변경 (회원 수 기반 진입 점수, 응원 자격)
-- 이미 schema.sql로 테이블을 만든 DB에 한 번만 실행한다. 새로 만드는 DB는 schema.sql만 실행하면 된다.
USE boreumdal;

ALTER TABLE members
  ADD COLUMN region_updated_at DATETIME NULL AFTER region_code;

-- 이미 동네를 정한 회원은 지금 시각으로 채운다 (이후 쓰인 글에 응원 가능)
UPDATE members SET region_updated_at = NOW() WHERE region_code IS NOT NULL AND region_updated_at IS NULL;

ALTER TABLE posts
  ADD COLUMN audience_1    INT    NOT NULL DEFAULT 0 AFTER hidden,
  ADD COLUMN audience_2    INT    NOT NULL DEFAULT 0 AFTER audience_1,
  ADD COLUMN audience_3    INT    NOT NULL DEFAULT 0 AFTER audience_2,
  ADD COLUMN entry_half    DOUBLE NOT NULL AFTER audience_3,
  ADD COLUMN entry_gibbous DOUBLE NOT NULL AFTER entry_half,
  ADD COLUMN entry_full    DOUBLE NOT NULL AFTER entry_gibbous;
