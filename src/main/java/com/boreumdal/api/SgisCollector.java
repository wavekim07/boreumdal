package com.boreumdal.api;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.RegionDAO;
import com.boreumdal.model.CollectedRegion;

/**
 * 전국 읍면동 좌표·인구를 SGIS에서 받아 regions, region_population 에 저장하는 수집 프로그램.
 * Eclipse에서 SgisCollector.java 우클릭 > Run As > Java Application 으로 실행한다(웹 서버와 별개).
 * 키 파일: 실행 인자 → 프로젝트의 config/sgis.properties → 프로젝트 옆 ../설정/sgis.properties 순서로 찾는다.
 *          (모두 src 밖이라 WAR에 들어가지 않음)
 *
 * 내려가는 방식: 시도 → 시군구 → (일반구가 있으면 구) → 읍면동(8자리 코드).
 * 인구는 읍면동을 바로 가진 단위(시군구 또는 일반구)마다 한 번 호출한다.
 */
public class SgisCollector {

    public static final int BASE_YEAR = 2024;   // 2026-11-25 확인: 2024가 받을 수 있는 최신 연도

    private final SgisClient client;
    private final List<CollectedRegion> collected = new ArrayList<>();
    private final List<String> badCoord = new ArrayList<>();
    private final List<String> noPopulation = new ArrayList<>();
    private final List<String> emptyArea = new ArrayList<>();

    public SgisCollector(SgisClient client) {
        this.client = client;
    }

    public static void main(String[] args) throws Exception {
        Path keyFile = findKeyFile(args);
        long start = System.currentTimeMillis();

        SgisClient client = new SgisClient(keyFile);
        client.authenticate();
        System.out.println("SGIS 인증 성공 (토큰은 출력하지 않음)");

        SgisCollector collector = new SgisCollector(client);
        collector.collect();
        collector.printSummary(client.getCallCount(), System.currentTimeMillis() - start);

        int popRows = new RegionDAO().saveAll(collector.getValidRegions(), BASE_YEAR);
        System.out.printf("DB 저장 완료: regions %,d행, region_population %,d행 (%d년)%n",
                collector.getValidRegions().size(), popRows, BASE_YEAR);
    }

    private static Path findKeyFile(String[] args) {
        if (args.length > 0) return Path.of(args[0]);
        for (String candidate : new String[] {"config/sgis.properties", "../설정/sgis.properties"}) {
            Path p = Path.of(candidate);
            if (java.nio.file.Files.exists(p)) return p;
        }
        throw new IllegalStateException("sgis.properties 를 찾지 못했습니다. config/sgis.properties 를 만들어 주세요.");
    }

    public void collect() throws Exception {
        for (SgisParser.StageItem sido : client.stage(null)) {
            System.out.println("수집 중: " + sido.name());
            for (SgisParser.StageItem sigungu : client.stage(sido.cd())) {
                walk(sido.name(), sigungu.name(), sigungu.cd());
            }
        }
    }

    /** 읍면동이 나올 때까지 내려간다. 일반구는 sigungu 를 "수원시 장안구"처럼 이어 붙인다. */
    private void walk(String sido, String sigungu, String cd) throws Exception {
        List<SgisParser.StageItem> children = client.stage(cd);
        if (children.isEmpty()) {
            emptyArea.add(cd + " " + sido + " " + sigungu);
            return;
        }
        boolean hasDong = children.stream().anyMatch(c -> RegionValidator.isDongCode(c.cd()));
        if (!hasDong) {
            for (SgisParser.StageItem gu : children) {
                walk(sido, sigungu + " " + gu.name(), gu.cd());
            }
            return;
        }
        Map<String, Integer> pop = client.population(BASE_YEAR, cd);
        for (SgisParser.StageItem d : children) {
            addDong(sido, sigungu, d, pop.get(d.cd()));
        }
    }

    /** 검증 규칙을 적용해 담는다. 좌표 이상 → 제외, 인구 없음 → 지역만 저장(퍼짐 계산에서는 빠짐). */
    void addDong(String sido, String sigungu, SgisParser.StageItem d, Integer population) {
        String label = d.cd() + " " + sido + " " + sigungu + " " + d.name();
        if (!RegionValidator.isDongCode(d.cd())) {
            emptyArea.add(label + " (8자리 코드 아님)");
            return;
        }
        if (!RegionValidator.isValidCoord(d.x(), d.y())) {
            badCoord.add(label + " x=" + d.x() + " y=" + d.y());
            return;
        }
        if (population == null) {
            noPopulation.add(label);
        }
        collected.add(new CollectedRegion(d.cd(), sido, sigungu, d.name(), d.x(), d.y(), population));
    }

    public List<CollectedRegion> getValidRegions() {
        return collected;
    }

    public List<String> getBadCoord() {
        return badCoord;
    }

    public List<String> getNoPopulation() {
        return noPopulation;
    }

    void printSummary(int calls, long millis) {
        long total = collected.stream().filter(c -> c.population() != null)
                .mapToLong(CollectedRegion::population).sum();
        System.out.println("==== 수집 요약 ====");
        System.out.printf("API 호출 %,d번, %.0f초%n", calls, millis / 1000.0);
        System.out.printf("저장할 읍면동 %,d곳, 인구 합계 %,d명%n", collected.size(), total);
        System.out.printf("좌표 이상으로 제외 %d곳%n", badCoord.size());
        badCoord.forEach(s -> System.out.println("  - " + s));
        System.out.printf("인구 자료 없음 %d곳 (지역은 저장, 퍼짐 계산에서 제외)%n", noPopulation.size());
        noPopulation.forEach(s -> System.out.println("  - " + s));
        if (!emptyArea.isEmpty()) {
            System.out.printf("하위 목록 없음·형식 이상 %d건%n", emptyArea.size());
            emptyArea.forEach(s -> System.out.println("  - " + s));
        }
    }
}
