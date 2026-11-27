package com.boreumdal.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.dao.RegionDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.model.Region;
import com.boreumdal.model.Stage;
import com.boreumdal.util.DBUtil;

/** 글 작성과 글 한 개 보기 */
public class PostService {

    public static final int MAX_LENGTH = 1000;

    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final RegionDAO regionDAO = new RegionDAO();
    private final ReachCalculator reachCalculator = new ReachCalculator();
    private final MoonCalculator moonCalculator = new MoonCalculator();

    /** 전국 읍면동은 서비스 중 바뀌지 않으므로 처음 한 번만 읽어 둔다 (수집기를 다시 돌리면 서버 재시작) */
    private static volatile List<Region> regions;
    private static volatile Map<String, Region> regionByCode;

    private void loadRegions() throws SQLException {
        if (regions != null) return;
        synchronized (PostService.class) {
            if (regions != null) return;
            List<Region> list = regionDAO.findAllWithPopulation();
            Map<String, Region> map = new HashMap<>();
            for (Region r : list) map.put(r.getRegionCode(), r);
            regionByCode = map;
            regions = list;
        }
    }

    /**
     * 글 작성. 한 트랜잭션에서: 글 저장 → 단계별 보이는 동 저장 → 잠재 응원자 수 집계 → 진입 점수 저장.
     * @return 새 글 번호
     * @throws IllegalArgumentException 내용·동네 조건이 맞지 않을 때 (메시지를 화면에 보여 줌)
     */
    public long write(Member author, String content) throws SQLException {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) throw new IllegalArgumentException("내용을 입력해 주세요.");
        if (text.codePointCount(0, text.length()) > MAX_LENGTH) {
            throw new IllegalArgumentException("글은 " + MAX_LENGTH + "자까지 쓸 수 있어요.");
        }
        if (!author.isHasRegion()) throw new IllegalArgumentException("먼저 내 동네를 설정해 주세요.");

        loadRegions();
        Region origin = regionByCode.get(author.getRegionCode());
        if (origin == null) throw new IllegalArgumentException("내 동네 정보를 찾을 수 없어요. 동네를 다시 설정해 주세요.");
        List<ReachCalculator.Row> rows = reachCalculator.calculate(origin, regions);

        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try {
                long id = postDAO.insert(c, author.getId(), origin.getRegionCode(), text, Thresholds.fromAudience(0, 0, 0));
                postDAO.insertReach(c, id, rows);
                int[] audience = postDAO.countAudience(c, id);
                postDAO.updateSnapshot(c, id, audience,
                        Thresholds.fromAudience(audience[0], audience[1], audience[2]));
                c.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** 글 보기 결과. canView가 false면 화면에 내용을 보여 주지 않는다. */
    public record View(Post post, boolean canView, boolean author, long[][] reach,
                       String cheerBlockedReason, boolean cheered) {
    }

    /** 글 한 개를 지금 시각 기준으로 계산해서 돌려준다. 글이 없으면 null */
    public View view(long postId, Member viewer) throws SQLException {
        Post p = postDAO.findById(postId);
        if (p == null) return null;
        boolean isAuthor = viewer != null && viewer.getId() == p.getMemberId();

        LocalDateTime now = cheerDAO.now();
        List<LocalDateTime> cheers = cheerDAO.findTimes(postId);
        Thresholds th = p.getThresholds();
        MoonCalculator.Result r = moonCalculator.evaluate(cheers, now, th);
        Stage stage = p.isSpreadBlocked() ? Stage.CRESCENT : r.stage();   // 확산 정지 글은 초승달 범위 고정
        p.setScore(r.score());
        p.setCurrentStage(stage);
        p.setExpired(moonCalculator.isExpired(p.getCreatedAt(), cheers, now, th));
        p.setCheerCount(cheers.size());

        boolean canView = isAuthor || (!p.isHidden() && !p.isExpired() && visibleTo(p, stage, viewer));
        if (!canView) return new View(p, false, isAuthor, null, null, false);

        // 응원 버튼 표시용 (실제 저장 때 CheerService가 DB 값으로 다시 확인한다)
        boolean cheered = viewer != null && cheerDAO.exists(postId, viewer.getId());
        String blocked = viewer == null ? "로그인해 주세요."
                : CheerRules.reason(p, stage, p.isExpired(), viewer.getId(), viewer.getRegionCode(),
                        viewer.getRegionUpdatedAt(), postDAO.reachStageOf(postId, viewer.getRegionCode()));
        return new View(p, true, isAuthor, postDAO.reachSummary(postId), blocked, cheered);
    }

    /** 지금 단계에서 viewer의 동네에 보이는가: 보름달이면 전국, 아니면 내 동이 처음 보이는 단계 <= 현재 단계 */
    private boolean visibleTo(Post p, Stage stage, Member viewer) throws SQLException {
        if (stage == Stage.FULL) return true;
        if (viewer == null || !viewer.isHasRegion()) return false;
        int reach = postDAO.reachStageOf(p.getId(), viewer.getRegionCode());
        return reach >= 1 && reach <= stage.getLevel();
    }
}
