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
    private final com.boreumdal.dao.CommentDAO commentDAO = new com.boreumdal.dao.CommentDAO();

    /** @param stageFilter 0이면 전체, 1~4면 그 단계만 */
    public Page feed(Member viewer, String keyword, Sort sort, int stageFilter, int page) throws SQLException {
        List<Post> visible = visibleNow(viewer, keyword, stageFilter);

        // 같은 초에 쓴 글은 번호가 큰 쪽이 나중 글
        Comparator<Post> latest = Comparator.comparing(Post::getCreatedAt).thenComparingLong(Post::getId).reversed();
        visible.sort(switch (sort) {
            case LATEST -> latest;
            case SCORE -> Comparator.comparingDouble(Post::getScore).reversed().thenComparing(latest);
            case FADING -> Comparator.comparingDouble(Post::getScore).thenComparing(latest);
        });
        Page result = paginate(visible, page);
        // 피드 카드용: 이미 응원했는지, 쓴 지 얼마나 됐는지 (이 페이지 글만)
        List<Long> ids = new ArrayList<>();
        for (Post p : result.items()) ids.add(p.getId());
        java.util.Set<Long> cheered = cheerDAO.cheeredAmong(viewer.getId(), ids);
        LocalDateTime now = cheerDAO.now();
        for (Post p : result.items()) {
            p.setCheeredByMe(cheered.contains(p.getId()));
            p.setAgoText(ago(p.getCreatedAt(), now));
        }
        return result;
    }

    /** 방금 / N분 전 / N시간 전 / N일 전 */
    static String ago(LocalDateTime t, LocalDateTime now) {
        long min = java.time.Duration.between(t, now).toMinutes();
        if (min < 1) return "방금";
        if (min < 60) return min + "분 전";
        if (min < 60 * 24) return (min / 60) + "시간 전";
        return (min / (60 * 24)) + "일 전";
    }

    /** 지금 내 동네 하늘에 보이는 글 전부 (내 글 포함, 사라진 달 제외). 홈 화면도 이것을 쓴다 */
    public List<Post> visibleNow(Member viewer, String keyword, int stageFilter) throws SQLException {
        List<Post> candidates = postDAO.findFeedCandidates(viewer.getId(), viewer.getRegionCode(), keyword);
        List<Long> ids = new ArrayList<>();
        for (Post p : candidates) ids.add(p.getId());
        Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
        LocalDateTime now = cheerDAO.now();

        List<Post> visible = new ArrayList<>();
        for (Post p : candidates) {
            List<LocalDateTime> times = cheers.getOrDefault(p.getId(), List.of());
            MoonState.apply(p, times, now);
            Stage stage = p.getCurrentStage();
            if (p.isExpired()) continue;                                  // 사라진 달은 피드에서 뺌
            boolean mine = p.getMemberId() == viewer.getId();
            boolean reaches = stage == Stage.FULL
                    || (p.getMyReachStage() >= 1 && p.getMyReachStage() <= stage.getLevel());
            if (!mine && !reaches) continue;                              // 지금 내 동네까지 안 온 글
            if (stageFilter >= 1 && stageFilter <= 4 && stage.getLevel() != stageFilter) continue;
            visible.add(p);
        }
        return visible;
    }

    private Page paginate(List<Post> visible, int page) throws SQLException {
        int total = visible.size();
        int totalPages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(Math.max(1, page), totalPages);
        int from = (current - 1) * PAGE_SIZE;
        List<Post> items = visible.subList(from, Math.min(from + PAGE_SIZE, total));
        List<Long> pageIds = new ArrayList<>();
        for (Post p : items) pageIds.add(p.getId());
        Map<Long, Integer> comments = commentDAO.countByPosts(pageIds);   // 이 페이지 글만 댓글 수 세기
        for (Post p : items) p.setCommentCount(comments.getOrDefault(p.getId(), 0));
        return new Page(new ArrayList<>(items), current, totalPages, total);
    }
}
