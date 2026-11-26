package com.boreumdal.api;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** 2026-11-25에 실제로 받은 강남구 응답으로 파싱·검증 규칙을 확인한다. */
class SgisParserTest {

    private JsonObject load(String name) throws Exception {
        try (var r = new InputStreamReader(getClass().getResourceAsStream("/sgis/" + name), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    @Test
    void stage_강남구_22개동_좌표가_숫자로() throws Exception {
        List<SgisParser.StageItem> list = SgisParser.parseStage(load("stage_gangnam_emd.json"));
        assertEquals(22, list.size());
        SgisParser.StageItem gaepo1 = list.stream().filter(i -> i.cd().equals("11230680")).findFirst().orElseThrow();
        assertEquals("개포1동", gaepo1.name());
        assertEquals(961300, gaepo1.x());
        assertEquals(1942155, gaepo1.y());
        assertTrue(list.stream().allMatch(i -> RegionValidator.isDongCode(i.cd())));
    }

    @Test
    void population_강남구_합계_528194() throws Exception {
        Map<String, Integer> pop = SgisParser.parsePopulation(load("pop_gangnam_2024.json"));
        assertEquals(22, pop.size());
        assertEquals(14051, pop.get("11230510"));   // 신사동
        assertEquals(528_194, pop.values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void 주소코드와_인구코드가_일치() throws Exception {
        Set<String> stage = SgisParser.parseStage(load("stage_gangnam_emd.json")).stream()
                .map(SgisParser.StageItem::cd).collect(Collectors.toSet());
        assertEquals(stage, SgisParser.parsePopulation(load("pop_gangnam_2024.json")).keySet());
    }

    @Test
    void 좌표_검증_구월2동_오류값_제외() {
        assertTrue(RegionValidator.isValidCoord(961300, 1942155));
        assertFalse(RegionValidator.isValidCoord(930000, 11939985));   // 실제 오류값 (한 자리 많음)
        assertFalse(RegionValidator.isValidCoord(Double.NaN, 1942155));
        assertFalse(RegionValidator.isDongCode("11230"));
    }

    @Test
    void 수집기_검증_적용() {
        SgisCollector c = new SgisCollector(null);
        c.addDong("서울특별시", "강남구", new SgisParser.StageItem("11230680", "개포1동", 961300, 1942155), 20000);
        c.addDong("인천광역시", "남동구", new SgisParser.StageItem("23050521", "구월2동", 930000, 11939985), 30000);
        c.addDong("경기도", "광명시", new SgisParser.StageItem("31060510", "광명1동", 948000, 1940000), null);
        assertEquals(2, c.getValidRegions().size());
        assertEquals(1, c.getBadCoord().size());
        assertEquals(1, c.getNoPopulation().size());
    }
}
