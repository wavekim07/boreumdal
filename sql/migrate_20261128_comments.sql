-- 댓글 (2026-11-28 추가)
-- 글을 지금 볼 수 있는 회원만 쓸 수 있다. 응원 점수에는 들어가지 않는다.
-- 지운 댓글은 deleted=1 로 남겨 "이웃 N" 번호가 바뀌지 않게 한다.
USE boreumdal;
CREATE TABLE comments (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  post_id     BIGINT        NOT NULL,
  member_id   BIGINT        NOT NULL,
  content     VARCHAR(300)  NOT NULL,
  deleted     TINYINT(1)    NOT NULL DEFAULT 0,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_comments_post (post_id, id),
  CONSTRAINT fk_comments_post FOREIGN KEY (post_id) REFERENCES posts (id),
  CONSTRAINT fk_comments_member FOREIGN KEY (member_id) REFERENCES members (id)
);
