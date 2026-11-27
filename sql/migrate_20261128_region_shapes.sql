-- 마음 지도용 행정구역 경계 (2026-11-28 추가)
-- SGIS addr/stage.json(pg_yn=1)에서 받은 경계를 점을 줄여 SVG 경로로 저장한다 (SgisBoundaryCollector)
USE boreumdal;

CREATE TABLE IF NOT EXISTS region_shapes (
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
