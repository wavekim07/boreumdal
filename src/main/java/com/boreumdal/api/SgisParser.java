package com.boreumdal.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** SGIS 응답 JSON → Java 객체. HTTP와 분리해서 저장된 샘플 응답으로 테스트한다. */
public final class SgisParser {

    private SgisParser() {
    }

    /** stage.json 한 줄: 코드, 이름, UTM-K 좌표(문자열로 오므로 숫자로 바꿈). */
    public record StageItem(String cd, String name, double x, double y) {
    }

    public static List<StageItem> parseStage(JsonObject json) {
        List<StageItem> list = new ArrayList<>();
        for (JsonElement e : results(json)) {
            JsonObject o = e.getAsJsonObject();
            list.add(new StageItem(
                    text(o, "cd"),
                    text(o, "addr_name"),
                    number(o, "x_coor"),
                    number(o, "y_coor")));
        }
        return list;
    }

    /** stage.json(pg_yn=1) 한 줄: 코드, 이름, 중심 좌표, 경계 WKT(UTM-K) */
    public record ShapeItem(String cd, String name, double x, double y, String wkt) {
    }

    public static List<ShapeItem> parseStageShapes(JsonObject json) {
        List<ShapeItem> list = new ArrayList<>();
        for (JsonElement e : results(json)) {
            JsonObject o = e.getAsJsonObject();
            list.add(new ShapeItem(text(o, "cd"), text(o, "addr_name"),
                    number(o, "x_coor"), number(o, "y_coor"), text(o, "pg")));
        }
        return list;
    }

    public static Map<String, Integer> parsePopulation(JsonObject json) {
        Map<String, Integer> map = new HashMap<>();
        for (JsonElement e : results(json)) {
            JsonObject o = e.getAsJsonObject();
            String cd = text(o, "adm_cd");
            String pop = text(o, "population");
            if (cd == null || pop == null || pop.isBlank()) continue;
            map.put(cd, Integer.parseInt(pop.trim()));
        }
        return map;
    }

    private static JsonArray results(JsonObject json) {
        JsonElement r = json.get("result");
        return (r != null && r.isJsonArray()) ? r.getAsJsonArray() : new JsonArray();
    }

    private static String text(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return (e == null || e.isJsonNull()) ? null : e.getAsString();
    }

    /** 좌표가 비어 있으면 NaN → 검증에서 걸러진다. */
    private static double number(JsonObject o, String key) {
        String s = text(o, key);
        if (s == null || s.isBlank()) return Double.NaN;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }
}
