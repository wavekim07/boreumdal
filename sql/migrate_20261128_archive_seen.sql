-- 내 달 보관함 알림 (2026-11-28 추가)
-- 글쓴이가 보관함에서 마지막으로 확인한 최고 단계. max_stage 가 이보다 크면 "새로 차오름" 표시
USE boreumdal;
ALTER TABLE posts ADD COLUMN owner_seen_stage TINYINT NOT NULL DEFAULT 1 AFTER max_stage;
-- 기존 글은 이미 확인한 것으로 (갑자기 알림이 쏟아지지 않게)
UPDATE posts SET owner_seen_stage = max_stage;
