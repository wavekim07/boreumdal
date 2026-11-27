package com.boreumdal.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;

/**
 * 홈 화면: 로그인한 사람에게 "지금 내 동네 하늘" 요약을 보여 준다.
 * 숫자는 동네 피드와 같은 계산(FeedService.visibleNow)을 그대로 쓴다.
 */
public class HomeService {

    /**
     * @param visible    지금 내 동네에 보이는 달 수 (내 글 포함)
     * @param fromAway   그중 다른 동네에서 떠올라 퍼져 온 달 수
     * @param sentToday  최근 24시간 내가 보낸 응원 수
     * @param myMoon     지금 떠 있는 내 달 중 가장 최근 것 (없으면 null)
     * @param brightest  가장 밝은 달 3개
     * @param waiting    곧 저물 것 같은데 내가 아직 응원하지 않은 이웃의 달 3개 (응원을 기다리는 달)
     */
    public record Home(int visible, int fromAway, int sentToday, Post myMoon, List<Post> brightest, List<Post> waiting) {
    }

    private final FeedService feedService = new FeedService();
    private final CheerDAO cheerDAO = new CheerDAO();

    public Home home(Member me) throws SQLException {
        List<Post> all = feedService.visibleNow(me, null, 0);
        LocalDateTime now = cheerDAO.now();

        int fromAway = 0;
        Post myMoon = null;
        List<Post> others = new ArrayList<>();
        for (Post p : all) {
            boolean mine = p.getMemberId() == me.getId();
            if (!p.getOriginRegionCode().equals(me.getRegionCode())) fromAway++;
            if (mine) {
                if (myMoon == null || p.getCreatedAt().isAfter(myMoon.getCreatedAt())) myMoon = p;
            } else {
                others.add(p);
            }
        }

        List<Post> brightest = new ArrayList<>(all);
        brightest.sort(Comparator.comparingDouble(Post::getScore).reversed()
                .thenComparing(Post::getCreatedAt, Comparator.reverseOrder()));
        brightest = new ArrayList<>(brightest.subList(0, Math.min(3, brightest.size())));

        List<Long> ids = new ArrayList<>();
        for (Post p : others) ids.add(p.getId());
        Set<Long> cheered = cheerDAO.cheeredAmong(me.getId(), ids);
        List<Post> waiting = new ArrayList<>();
        for (Post p : others) if (!cheered.contains(p.getId())) waiting.add(p);
        waiting.sort(Comparator.comparing(Post::getExpireAt, Comparator.nullsLast(Comparator.naturalOrder())));
        waiting = new ArrayList<>(waiting.subList(0, Math.min(3, waiting.size())));

        return new Home(all.size(), fromAway, cheerDAO.countSentSince(me.getId(), now.minusHours(24)),
                myMoon, brightest, waiting);
    }
}
