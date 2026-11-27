package com.boreumdal.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.List;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.MemberDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.model.Stage;
import com.boreumdal.util.DBUtil;

/**
 * 응원 저장. 순서(설계 리뷰 답변 2번):
 * 글 행 잠금(FOR UPDATE, 트랜잭션 첫 조회) → 자격 확인 → 응원 INSERT → 다시 계산 → 최고 단계 갱신 → 커밋.
 * 잠금을 맨 앞에 두어야 MySQL 기본 격리 수준에서 먼저 커밋된 다른 사람의 응원을 본다.
 */
public class CheerService {

    /** 응원 결과 (화면에 JSON으로 보냄) */
    public record Result(boolean ok, String message, Stage stage, Stage before, double score, int cheerCount,
                         String fallIn, String expireIn) {
    }

    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final MoonCalculator calc = new MoonCalculator();

    public Result cheer(long memberId, long postId) throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try {
                Post p = postDAO.lockForCheer(c, postId);
                if (p == null) {
                    c.rollback();
                    return fail("없는 글이에요.");
                }
                LocalDateTime now = cheerDAO.now(c);
                List<LocalDateTime> cheers = cheerDAO.findTimes(c, postId);
                Thresholds th = p.getThresholds();
                MoonCalculator.Result before = calc.evaluate(cheers, now, th);
                boolean expired = calc.isExpired(p.getCreatedAt(), cheers, now, th);

                Member m = memberDAO.findRegionInfo(c, memberId);
                int reach = m == null ? 0 : postDAO.reachStageOf(c, postId, m.getRegionCode());
                String why = CheerRules.reason(p, before.stage(), expired, memberId,
                        m == null ? null : m.getRegionCode(), m == null ? null : m.getRegionUpdatedAt(), reach);
                if (why != null) {
                    c.rollback();
                    return fail(why);
                }

                try {
                    cheerDAO.insert(c, postId, memberId, now);
                } catch (SQLIntegrityConstraintViolationException dup) {
                    c.rollback();
                    return fail("이미 응원한 글이에요.");
                }
                cheers.add(now);
                MoonCalculator.Result after = calc.evaluate(cheers, now, th);
                postDAO.raiseMaxStage(c, postId, after.maxStage().getLevel());
                c.commit();
                MoonCalculator.Forecast f = calc.forecast(p.getCreatedAt(), cheers, now, th);
                String fallIn = after.stage() == Stage.CRESCENT || f.fallAt() == null ? null : MoonState.remain(now, f.fallAt());
                return new Result(true, after.stage().getLevel() > before.stage().getLevel()
                        ? "달이 차올라 " + after.stage().getEmoji() + " " + after.stage().getLabel() + "이 됐어요!" : "응원했어요.",
                        after.stage(), before.stage(), after.score(), cheers.size(), fallIn, MoonState.remain(now, f.expireAt()));
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static Result fail(String message) {
        return new Result(false, message, null, null, 0, 0, null, null);
    }
}
