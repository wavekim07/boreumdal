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
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;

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
        public int fullPercent() { return posts == 0 ? 0 : Math.round(full * 100f / posts); }
    }

    /** @param together 함께한 마음: 이 기간에 오간 응원·댓글 (순위 위 한 문장) */
    public record Stats(Period period, LocalDateTime from, LocalDateTime to, int posts, int cheers, int fullCount,
                        List<Ranked> top, Together together) {
    }

    /**
     * 함께한 마음: 주민 수를 분모로 쓰지 않고, 이 기간 동안 회원들이 실제로 주고받은 것만 센다.
     * (언제 쓴 글이든 이 기간에 보낸 응원·댓글이면 포함)
     */
    public record Together(int cheerers, int cheeredPosts, int comments) {
    }

    /** 표본이 적은 묶음은 흐리게 (설계 8장: 글 5개 미만) */
    static final int SMALL_SAMPLE = 5;
    static final int TOP_N = 10;

    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final com.boreumdal.dao.CommentDAO commentDAO = new com.boreumdal.dao.CommentDAO();
    private final PostService postService = new PostService();

    private static LocalDateTime start(Period period, LocalDateTime now) {
        return period == Period.WEEK
                ? now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay()
                : now.toLocalDate().withDayOfMonth(1).atStartOfDay();
    }

    /** 기간 안에 떠오른 글을 불러와 단계·응원 수를 계산해 둔다. cheersOut[0] 에 기간 안 응원 수를 담는다 */
    private List<Post> loadPosts(LocalDateTime from, LocalDateTime now, int[] cheersOut) throws SQLException {
        List<Post> posts = postDAO.findCreatedBetween(from, now.plusSeconds(1), 0);
        List<Long> ids = new ArrayList<>();
        for (Post p : posts) ids.add(p.getId());
        Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
        for (Post p : posts) {
            List<LocalDateTime> times = cheers.getOrDefault(p.getId(), List.of());
            MoonState.apply(p, times, now);
            for (LocalDateTime t : times) if (!t.isBefore(from)) cheersOut[0]++;
        }
        return posts;
    }

    /** 시·도별 달 (마음 지도 전국 보기 패널). 글이 처음 떠오른 시·도 기준, 달이 많은 순 */
    public List<Group> bySido(Period period) throws SQLException {
        LocalDateTime now = cheerDAO.now();
        List<Post> posts = loadPosts(start(period, now), now, new int[1]);
        Map<String, int[]> sido = new LinkedHashMap<>();       // [글, 보름달, 최고단계 합]
        for (Post p : posts) add(sido.computeIfAbsent(p.getOriginRegionName().split(" ")[0], k -> new int[3]), p);
        List<Group> bySido = groups(sido);
        bySido.sort(Comparator.comparingInt(Group::posts).reversed());
        return bySido;
    }

    public Stats stats(Period period, Member viewer) throws SQLException {
        LocalDateTime now = cheerDAO.now();
        LocalDateTime from = start(period, now);
        int[] cheerTotal = new int[1];
        List<Post> posts = loadPosts(from, now, cheerTotal);
        int full = 0;
        for (Post p : posts) if (p.getMaxStage() == 4) full++;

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

        int[] c = cheerDAO.countActivitySince(from);
        Together together = new Together(c[0], c[1], commentDAO.countSince(from));
        return new Stats(period, from, now, posts.size(), cheerTotal[0], full, top, together);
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

}
