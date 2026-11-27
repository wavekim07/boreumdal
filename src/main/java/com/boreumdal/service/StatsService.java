package com.boreumdal.service;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.dao.RegionDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.model.Region;

/**
 * 이달의 달: 기간(이번 주 / 이번 달) 동안 가장 높이 차오른 달 순위와 통계.
 * 설계 8장 마음 지도 지표 중 1(지역별 글 수·보름달 비율), 2(작은 동네도 공평하게 퍼지는가), 4(시간대별 응원)를 여기서 보여 준다.
 * 지표 3(우리 동네까지 퍼져 온 글)은 마음 지도의 우리 동네 보기에 있다.
 */
public class StatsService {

    public enum Period { WEEK, MONTH;
        public static Period of(String s) { return "month".equals(s) ? MONTH : WEEK; }
    }

    /** 순위 한 줄. canView 가 false 면 내용을 보여 주지 않는다 (아직 내 동네에 안 온 글) */
    public record Ranked(int rank, Post post, String area, boolean canView) {
    }

    /** 지역 묶음 하나 (시도 또는 작성 동 인구 규모) */
    public record Group(String name, int posts, int full, double avgMaxStage, boolean small) {
        public int getFullPercent() { return posts == 0 ? 0 : Math.round(full * 100f / posts); }
    }

    public record Stats(Period period, LocalDateTime from, LocalDateTime to, int posts, int cheers, int fullCount,
                        List<Ranked> top, List<Group> bySido, List<Group> bySize, int[] cheersByHour, int maxHour) {
    }

    /** 표본이 적은 묶음은 흐리게 (설계 8장: 글 5개 미만) */
    static final int SMALL_SAMPLE = 5;
    static final int TOP_N = 10;

    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final RegionDAO regionDAO = new RegionDAO();
    private final PostService postService = new PostService();

    private static volatile Map<String, Region> regionCache;

    public Stats stats(Period period, Member viewer) throws SQLException {
        LocalDateTime now = cheerDAO.now();
        LocalDateTime from = period == Period.WEEK
                ? now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
                : now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        List<Post> posts = postDAO.findCreatedBetween(from, now.plusSeconds(1), 0);
        List<Long> ids = new ArrayList<>();
        for (Post p : posts) ids.add(p.getId());
        Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);

        int cheerTotal = 0, full = 0;
        int[] byHour = new int[24];
        for (Post p : posts) {
            List<LocalDateTime> times = cheers.getOrDefault(p.getId(), List.of());
            MoonState.apply(p, times, now);
            for (LocalDateTime t : times) {
                if (!t.isBefore(from)) { cheerTotal++; byHour[t.getHour()]++; }
            }
            if (p.getMaxStage() == 4) full++;
        }

        // 순위: 최고 도달 단계 → 응원 수 → 먼저 쓴 글
        List<Post> sorted = new ArrayList<>(posts);
        sorted.sort(Comparator.comparingInt(Post::getMaxStage).reversed()
                .thenComparing(Comparator.comparingInt(Post::getCheerCount).reversed())
                .thenComparing(Post::getCreatedAt));
        List<Ranked> top = new ArrayList<>();
        for (Post p : sorted.subList(0, Math.min(TOP_N, sorted.size()))) {
            PostService.View v = viewer == null ? null : postService.view(p.getId(), viewer);
            top.add(new Ranked(top.size() + 1, p, area(p.getOriginRegionName()), v != null && v.canView()));
        }

        Map<String, Region> regions = regions();
        Map<String, int[]> sido = new LinkedHashMap<>();       // [글, 보름달, 최고단계 합]
        Map<String, int[]> size = new LinkedHashMap<>();
        for (String k : new String[] {"작은 동 (1만 명 미만)", "중간 동 (1만~3만 명)", "큰 동 (3만 명 이상)"}) size.put(k, new int[3]);
        for (Post p : posts) {
            String sidoName = p.getOriginRegionName().split(" ")[0];
            add(sido.computeIfAbsent(sidoName, k -> new int[3]), p);
            Region r = regions.get(p.getOriginRegionCode());
            if (r == null) continue;
            int pop = r.getPopulation();
            add(size.get(pop < 10_000 ? "작은 동 (1만 명 미만)" : pop < 30_000 ? "중간 동 (1만~3만 명)" : "큰 동 (3만 명 이상)"), p);
        }
        List<Group> bySido = groups(sido);
        bySido.sort(Comparator.comparingInt(Group::posts).reversed());
        int maxHour = 0;
        for (int h : byHour) maxHour = Math.max(maxHour, h);
        return new Stats(period, from, now, posts.size(), cheerTotal, full, top, bySido, groups(size), byHour, maxHour);
    }

    private static void add(int[] g, Post p) {
        g[0]++;
        if (p.getMaxStage() == 4) g[1]++;
        g[2] += p.getMaxStage();
    }

    private static List<Group> groups(Map<String, int[]> m) {
        List<Group> list = new ArrayList<>();
        m.forEach((k, g) -> list.add(new Group(k, g[0], g[1],
                g[0] == 0 ? 0 : Math.round(g[2] * 10.0 / g[0]) / 10.0, g[0] < SMALL_SAMPLE)));
        return list;
    }

    /** 순위에는 동까지 말고 시군구까지만 (익명 글을 좁혀 보지 못하게) */
    static String area(String originName) {
        String[] w = originName.split(" ");
        return w.length >= 3 ? String.join(" ", java.util.Arrays.copyOf(w, w.length - 1)) : originName;
    }

    private Map<String, Region> regions() throws SQLException {
        if (regionCache == null) {
            Map<String, Region> m = new java.util.HashMap<>();
            for (Region r : regionDAO.findAllWithPopulation()) m.put(r.getRegionCode(), r);
            regionCache = m;
        }
        return regionCache;
    }
}
