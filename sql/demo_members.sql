-- 시연·시험용 회원 (비밀번호 모두 demo1234, jBCrypt 해시)
-- 실행 후에 쓴 글부터 이 회원들이 잠재 응원자로 세어지고 응원할 수 있다 (동네를 정한 시각 = 실행 시각).
-- 여러 번 실행해도 같은 아이디는 다시 넣지 않는다 (INSERT IGNORE).
USE boreumdal;

SET @pw = '$2a$10$FYNPJben6orE3REjurH0aek/XM8W94Blo9hqs2uRVhWK29uogXpo2';

INSERT IGNORE INTO members (user_id, password_hash, nickname, region_code, region_updated_at) VALUES
  -- 서울 강북구 수유3동 (초승달 범위)
  ('demo01', @pw, '수유이웃1', '11090650', NOW()),
  ('demo02', @pw, '수유이웃2', '11090650', NOW()),
  ('demo03', @pw, '수유이웃3', '11090650', NOW()),
  ('demo04', @pw, '수유이웃4', '11090650', NOW()),
  -- 수유3동 글의 반달 범위 (가까운 동부터 누적 20만 명: 수유2동, 번1동, 미아동 등 10곳)
  ('demo05', @pw, '수유2동이웃', '11090640', NOW()),
  ('demo06', @pw, '번1동이웃',   '11090600', NOW()),
  ('demo07', @pw, '미아동이웃',  '11090700', NOW()),
  -- 범위 밖 (전남 진도군 조도면): 보름달이 되기 전에는 글이 보이지 않아야 한다
  ('demo08', @pw, '조도면이웃',  '36670360', NOW());
