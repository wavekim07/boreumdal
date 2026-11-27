package com.boreumdal.map;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** 2026-11-25에 실제로 받은 강남구 읍면동 경계(pg_yn=1)로 확인한다. */
class ShapeTest {

    private JsonObject gangnam() throws Exception {
        try (var r = new InputStreamReader(getClass().getResourceAsStream("/sgis/stage_gangnam_emd_pg1.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    @Test
    void 정사각형_넓이와_SVG_y뒤집기() {
        List<Shape.Ring> rings = Shape.parseWkt("POLYGON((0 0,10 0,10 10,0 10,0 0))");
        assertEquals(1, rings.size());
        assertEquals(100.0, Shape.area(rings.get(0)), 1e-9);
        assertEquals("M0 0L10 0L10 -10L0 -10Z", Shape.toSvgPath(rings));
    }

    @Test
    void 구멍있는_멀티폴리곤은_고리_3개() {
        String wkt = "MULTIPOLYGON(((0 0,100 0,100 100,0 100,0 0),(10 10,20 10,20 20,10 20,10 10)),((200 0,210 0,210 10,200 10,200 0)))";
        assertEquals(3, Shape.parseWkt(wkt).size());
    }

    @Test
    void 줄여도_넓이_차이는_작고_점은_줄어든다() throws Exception {
        int before = 0, after = 0;
        for (JsonElement e : gangnam().getAsJsonArray("result")) {
            List<Shape.Ring> rings = Shape.parseWkt(e.getAsJsonObject().get("pg").getAsString());
            List<Shape.Ring> s = Shape.simplify(rings, 15, 0);
            double a0 = rings.stream().mapToDouble(Shape::area).sum();
            double a1 = s.stream().mapToDouble(Shape::area).sum();
            assertEquals(a0, a1, a0 * 0.02, "넓이 2% 이상 달라짐: " + e.getAsJsonObject().get("addr_name"));
            before += Shape.pointCount(rings);
            after += Shape.pointCount(s);
        }
        assertTrue(after < before, "점이 줄어야 함");
        System.out.printf("강남구 22개 동 점 수 %d → %d%n", before, after);
    }

    @Test
    void 작은_섬은_빠지고_가장_큰_고리는_남는다() {
        String wkt = "MULTIPOLYGON(((0 0,1000 0,1000 1000,0 1000,0 0)),((5000 0,5010 0,5010 10,5000 10,5000 0)))";
        List<Shape.Ring> s = Shape.simplify(Shape.parseWkt(wkt), 1, 500);
        assertEquals(1, s.size());
        assertEquals(1_000_000.0, Shape.area(s.get(0)), 1e-6);
    }
}
