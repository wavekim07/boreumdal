package com.boreumdal.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.model.Stage;

/**
 * 동네 피드. 2단계로 만든다 (설계 리뷰 답변 질문 3):
 * 1) SQL: 보일 수도 있는 글 후보 + 응원 기록 한 번에 읽기
 * 2) Java: 글마다 지금 단계·만료를 계산해 "지금 내 동네에 보이는 글"만 남기고, 정렬·단계 필터·페이지 나누기
 */
public class FeedService {

    public static final int PAGE_SIZE = 10;

    /** 정렬: 최신순, 응원순(지금 점수 높은 순), 곧 사라질 순(점수 낮은 순) */
    public enum Sort { LATEST, SCORE, FADING;
        public static Sort of(String s) {
            try { return s == null ? LATEST : Sort.valueOf(s.toUpperCase()); } catch (IllegalArgumentException e) { return LATEST; }
        }
    }

    public record Page(List<Post> items, int page, int totalPages, int total) {
    }

    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final MoonCalculator calc = new MoonCalculator();

    /** @param stageFilter 0이면 전체, 1~4면 그 단계만 */
    public Page feed(Member viewer, String keyword, Sort sort, int stageFilter, int page) throws SQLException {
        List<Post> candidates = postDAO.findFeedCandidates(viewer.getId(), viewer.getRegionCode(), keyword);
        List<Long> ids = new ArrayList<>();
        for (Post p : candidates) ids.add(p.getId());
        Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
        LocalDateTime now = cheerDAO.now();

        List<Post> visible = new ArrayList<>();
        for (Post p : candidates) {
            List<LocalDateTime> times = cheers.getOrDefault(p.getId(), List.of());
            Thresholds th = p.getThresholds();
            MoonCalculator.Result r = calc.evaluate(times, now, th);
            Stage stage = p.isSpreadBlocked() ? Stage.CRESCENT : r.stage();
            p.setScore(r.score());
            p.setCurrentStage(stage);
            p.setCheerCount(times.size());
            p.setExpired(calc.isExpired(p.getCreatedAt(), times, now, th));
            if (p.isExpired()) continue;                                  // 사라진 달은 피드에서 뺌
            boolean mine = p.getMemberId() == viewer.getId();
            boolean reaches = stage == Stage.FULL
                    || (p.getMyReachStage() >= 1 && p.getMyReachStage() <= stage.getLevel());
            if (!mine && !reaches) continue;                              // 지금 내 동네까지 안 온 글
            if (stageFilter >= 1 && stageFilter <= 4 && stage.getLevel() != stageFilter) continue;
            visible.add(p);
        }

        // 같은 초에 쓴 글은 번호가 큰 쪽이 나중 글
        Comparator<Post> latest = Comparator.comparing(Post::getCreatedAt).thenComparingLong(Post::getId).reversed();
        visible.sort(switch (sort) {
            case LATEST -> latest;
            case SCORE -> Comparator.comparingDouble(Post::getScore).reversed().thenComparing(latest);
            case FADING -> Comparator.comparingDouble(Post::getScore).thenComparing(latest);
        });

        int total = visible.size();
        int totalPages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(Math.max(1, page), totalPages);
        int from = (current - 1) * PAGE_SIZE;
        List<Post> items = visible.subList(from, Math.min(from + PAGE_SIZE, total));
        return new Page(new ArrayList<>(items), current, totalPages, total);
    }
}
