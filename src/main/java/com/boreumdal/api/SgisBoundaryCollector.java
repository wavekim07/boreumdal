package com.boreumdal.api;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.boreumdal.dao.ShapeDAO;
import com.boreumdal.map.Shape;
import com.boreumdal.model.RegionShape;

/**
 * 마음 지도용 행정구역 경계를 SGIS addr/stage.json(pg_yn=1)에서 받아 region_shapes 에 저장하는 수집 프로그램.
 * Eclipse에서 이 파일 우클릭 > Run As > Java Application. 키 파일 찾는 순서는 SgisCollector 와 같다.
 *
 * 받는 것: 시도 17곳(전국 지도) · 시군구/일반구(동네 지도 바깥선) · 읍면동(동네 지도).
 * 점 줄이기 기준(미터): 시도 400 / 시군구 120 / 읍면동 15.
 *   - 전국 지도는 화면 폭 약 800px에 남북 약 600km → 1px ≈ 750m 이므로 400m 오차는 보이지 않음
 *   - 동네 지도는 구 하나(약 10km)를 800px에 → 1px ≈ 12m 이므로 15m 오차면 거의 보이지 않음
 * 작은 섬 빼기(제곱킬로미터): 시도 1 / 시군구 0.3 / 읍면동 없음 (가장 큰 땅은 늘 남김).
 * 결과는 DB 저장과 함께 ../작업자료/1_기획/api_샘플/region_shapes.tsv 로도 남긴다(확인·제출 SQL 만들기용).
 */
public class SgisBoundaryCollector {

    static final double[] TOLERANCE = {0, 400, 120, 15};
    static final double[] MIN_AREA = {0, 1_000_000, 300_000, 0};

    private final SgisClient client;
    private final List<RegionShape> shapes = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private int pointsBefore;

    public SgisBoundaryCollector(SgisClient client) {
        this.client = client;
    }

    public static void main(String[] args) throws Exception {
        Path keyFile = findKeyFile(args);
        long start = System.currentTimeMillis();
        SgisClient client = new SgisClient(keyFile);
        client.authenticate();
        System.out.println("SGIS 인증 성공 (토큰은 출력하지 않음)");

        SgisBoundaryCollector c = new SgisBoundaryCollector(client);
        c.collect();
        c.printSummary(client.getCallCount(), System.currentTimeMillis() - start);
        c.writeTsv(Path.of("../작업자료/1_기획/api_샘플/region_shapes.tsv"));
        new ShapeDAO().saveAll(c.shapes);
        System.out.printf("DB 저장 완료: region_shapes %,d행%n", c.shapes.size());
    }

    private static Path findKeyFile(String[] args) {
        if (args.length > 0) return Path.of(args[0]);
        for (String candidate : new String[] {"config/sgis.properties", "../설정/sgis.properties"}) {
            Path p = Path.of(candidate);
            if (Files.exists(p)) return p;
        }
        throw new IllegalStateException("sgis.properties 를 찾지 못했습니다. config/sgis.properties 를 만들어 주세요.");
    }

    public void collect() throws Exception {
        for (SgisParser.ShapeItem sido : children(null)) {
            System.out.println("수집 중: " + sido.name());
            add(sido, 1, null);
            for (SgisParser.ShapeItem sigungu : children(sido.cd())) {
                add(sigungu, 2, sido.cd());
                walk(sigungu);
            }
        }
    }

    /** 읍면동이 나올 때까지 내려간다 (SgisCollector.walk 와 같은 길). 일반구는 level 2, 부모는 시. */
    private void walk(SgisParser.ShapeItem area) throws Exception {
        List<SgisParser.ShapeItem> children = children(area.cd());
        boolean hasDong = children.stream().anyMatch(c -> RegionValidator.isDongCode(c.cd()));
        for (SgisParser.ShapeItem ch : children) {
            if (hasDong) {
                if (RegionValidator.isDongCode(ch.cd())) add(ch, 3, area.cd());
            } else {
                add(ch, 2, area.cd());
                walk(ch);
            }
        }
    }

    /**
     * 경계를 포함한 하위 목록. SGIS가 이 단위의 경계 요청에 오류를 주면(확인한 것은 읍면동 단위뿐)
     * 경계 없이 목록만 받아 아래 단계 수집은 계속하고, 문제 목록에 남긴다.
     */
    private List<SgisParser.ShapeItem> children(String cd) throws Exception {
        try {
            return client.stageWithShape(cd);
        } catch (SgisClient.SgisException e) {
            problems.add((cd == null ? "시도 목록" : cd) + " 경계 요청 실패, 목록만 받음: " + e.getMessage());
            List<SgisParser.ShapeItem> list = new ArrayList<>();
            for (SgisParser.StageItem i : client.stage(cd)) {
                list.add(new SgisParser.ShapeItem(i.cd(), i.name(), i.x(), i.y(), null));
            }
            return list;
        }
    }

    void add(SgisParser.ShapeItem item, int level, String parent) {
        List<Shape.Ring> rings = Shape.parseWkt(item.wkt());
        if (rings.isEmpty()) {
            problems.add(item.cd() + " " + item.name() + " (경계 없음)");
            return;
        }
        pointsBefore += Shape.pointCount(rings);
        List<Shape.Ring> s = Shape.simplify(rings, TOLERANCE[level], MIN_AREA[level]);
        shapes.add(new RegionShape(item.cd(), level, parent, item.name(), item.x(), item.y(),
                Shape.pointCount(s), Shape.toSvgPath(s)));
    }

    void printSummary(int calls, long millis) {
        System.out.println("==== 경계 수집 요약 ====");
        System.out.printf("API 호출 %,d번, %.0f초%n", calls, millis / 1000.0);
        for (int lv = 1; lv <= 3; lv++) {
            final int l = lv;
            long cnt = shapes.stream().filter(s -> s.level() == l).count();
            long pts = shapes.stream().filter(s -> s.level() == l).mapToLong(RegionShape::pointCount).sum();
            long chars = shapes.stream().filter(s -> s.level() == l).mapToLong(s -> s.svgPath().length()).sum();
            System.out.printf("level %d: %,d곳, 줄인 뒤 점 %,d개, 경로 %,d글자%n", l, cnt, pts, chars);
        }
        System.out.printf("줄이기 전 점 합계 %,d개%n", pointsBefore);
        System.out.printf("문제 %d건%n", problems.size());
        problems.forEach(p -> System.out.println("  - " + p));
    }

    void writeTsv(Path file) throws Exception {
        Files.createDirectories(file.getParent());
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            w.println("code\tlevel\tparent_code\tname\tcenter_x\tcenter_y\tpoint_count\tsvg_path");
            for (RegionShape s : shapes) {
                w.printf("%s\t%d\t%s\t%s\t%.0f\t%.0f\t%d\t%s%n", s.code(), s.level(),
                        s.parentCode() == null ? "" : s.parentCode(), s.name(),
                        s.centerX(), s.centerY(), s.pointCount(), s.svgPath());
            }
        }
        System.out.println("파일 저장: " + file.toAbsolutePath().normalize());
    }
}
