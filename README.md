# 보름달 (Boreumdal)

응원을 받을수록 더 넓은 동네로 퍼지는 익명 커뮤니티. 웹 프로그래밍 과제.

## 처음 한 번 설정

1. Eclipse: File > Import > Maven > Existing Maven Projects 로 이 폴더를 가져온다.
2. MySQL Workbench에서 `sql/schema.sql` 실행.
3. `src/main/resources/db.properties.example` 을 같은 폴더에 `db.properties` 로 복사하고 비밀번호를 채운다.
4. `config/sgis.properties.example` 을 `config/sgis.properties` 로 복사하고 SGIS 키를 채운다.
5. Tomcat 11에 올리고 `http://localhost:8080/Boreumdal/status` 에서 DB 연결을 확인한다.

## 지역 데이터 수집 (처음 한 번)

1. 키 파일은 `config/sgis.properties` 를 먼저 찾고, 없으면 프로젝트 옆 `../설정/sgis.properties` 를 쓴다.
2. Eclipse에서 `src/main/java/com/boreumdal/api/SgisCollector.java` 우클릭 > Run As > Java Application.
3. Console에 수집 요약(약 2분)과 "DB 저장 완료"가 나오면 끝. 다시 실행해도 중복되지 않고 값만 갱신된다.
4. 웹의 `/status` 에서 regions, region_population 행 수를 확인한다.

## 비밀값

- `db.properties`, `config/sgis.properties` 는 `.gitignore` 대상. GitHub·제출 압축에 넣지 않는다.
- `config/` 는 `src` 밖이라 WAR에 들어가지 않는다. `db.properties` 는 WAR에 들어가므로 제출용 WAR을 만들 때 비밀번호를 비운다.

## 구조

| 위치 | 역할 |
|---|---|
| `controller` | Servlet (요청 받기, JSP로 넘기기) |
| `service` | 규칙 계산 (`MoonRules` 숫자 모음, `MoonCalculator` 점수·단계·만료) |
| `dao` | DB 읽기·쓰기 |
| `model` | Member, Region, Post, Stage |
| `api` | SGIS 호출(`SgisClient`)과 수집 프로그램(`SgisCollector`) |
| `util` | DBUtil |
| `WEB-INF/views` | JSP (주소창으로 직접 못 열고 Servlet을 거쳐야 열림) |
