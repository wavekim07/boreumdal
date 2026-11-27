package com.boreumdal.api;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * SGIS OpenAPI3 호출. 키는 config/sgis.properties 에서 읽고, 키·토큰은 로그에 출력하지 않는다.
 * 사용한 경로·파라미터는 2026-11-25 실제 호출로 확인한 것과 같다(작업자료/1_기획/api_샘플/전국_수집_요약.md).
 */
public class SgisClient {

    private static final String BASE = "https://sgisapi.mods.go.kr/OpenAPI3";
    private static final int RETRY = 2;
    private static final long WAIT_MS = 150;       // 호출 사이 대기
    private static final int ERR_TOKEN = -401;     // 토큰 만료·오류

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final String consumerKey;
    private final String consumerSecret;
    private String accessToken;
    private int callCount;

    public SgisClient(Path keyFile) throws IOException {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(keyFile)) {
            props.load(in);
        }
        this.consumerKey = props.getProperty("consumer_key", "").trim();
        this.consumerSecret = props.getProperty("consumer_secret", "").trim();
        if (consumerKey.isEmpty() || consumerSecret.isEmpty()) {
            throw new IllegalStateException("sgis.properties 에 consumer_key, consumer_secret 을 채워 주세요.");
        }
    }

    /** 인증 토큰 발급 (약 4시간 유효). */
    public void authenticate() throws IOException, InterruptedException {
        JsonObject res = call("/auth/authentication.json"
                + "?consumer_key=" + enc(consumerKey)
                + "&consumer_secret=" + enc(consumerSecret));
        this.accessToken = res.getAsJsonObject("result").get("accessToken").getAsString();
    }

    /** 하위 행정구역 목록. cd 가 null 이면 시도 목록. */
    public List<SgisParser.StageItem> stage(String cd) throws IOException, InterruptedException {
        return SgisParser.parseStage(withToken(() -> {
            String q = "/addr/stage.json?accessToken=" + enc(accessToken);
            return cd == null ? q : q + "&cd=" + enc(cd);
        }));
    }

    /** 하위 행정구역 목록 + 경계(WKT). pg_yn=1 (2026-11-25 강남구 읍면동으로 확인한 파라미터) */
    public List<SgisParser.ShapeItem> stageWithShape(String cd) throws IOException, InterruptedException {
        return SgisParser.parseStageShapes(withToken(() -> {
            String q = "/addr/stage.json?accessToken=" + enc(accessToken) + "&pg_yn=1";
            return cd == null ? q : q + "&cd=" + enc(cd);
        }));
    }

    /** admCd(시군구 또는 일반구 5자리) 바로 아래 읍면동의 인구. key = 읍면동 코드 */
    public Map<String, Integer> population(int year, String admCd) throws IOException, InterruptedException {
        return SgisParser.parsePopulation(withToken(() -> "/stats/searchpopulation.json?accessToken=" + enc(accessToken)
                + "&year=" + year + "&adm_cd=" + enc(admCd) + "&low_search=1"));
    }

    public int getCallCount() {
        return callCount;
    }

    private interface Query {
        String build();
    }

    /** 토큰이 만료됐으면 한 번 다시 발급받고 같은 요청을 다시 보낸다. */
    private JsonObject withToken(Query query) throws IOException, InterruptedException {
        if (accessToken == null) authenticate();
        try {
            return call(query.build());
        } catch (SgisException e) {
            if (e.getErrCd() != ERR_TOKEN) throw e;
            authenticate();
            return call(query.build());
        }
    }

    private JsonObject call(String pathAndQuery) throws IOException, InterruptedException {
        IOException last = null;
        for (int attempt = 0; attempt <= RETRY; attempt++) {
            Thread.sleep(WAIT_MS * (attempt + 1));
            try {
                callCount++;
                HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + pathAndQuery))
                        .timeout(Duration.ofSeconds(30))
                        .GET().build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                JsonObject json = JsonParser.parseString(res.body()).getAsJsonObject();
                int errCd = json.has("errCd") ? json.get("errCd").getAsInt() : Integer.MIN_VALUE;
                if (errCd != 0) {
                    String msg = json.has("errMsg") ? json.get("errMsg").getAsString() : "응답 형식 오류";
                    throw new SgisException(errCd, msg);   // API가 준 오류는 재시도하지 않음
                }
                return json;
            } catch (SgisException e) {
                throw e;
            } catch (IOException | RuntimeException e) {
                last = (e instanceof IOException io) ? io : new IOException(e.getMessage(), e);
            }
        }
        throw last;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /** SGIS가 errCd 로 알려 준 오류. */
    public static class SgisException extends IOException {
        private final int errCd;

        public SgisException(int errCd, String message) {
            super("SGIS 오류 " + errCd + ": " + message);
            this.errCd = errCd;
        }

        public int getErrCd() {
            return errCd;
        }
    }
}
