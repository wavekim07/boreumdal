package com.boreumdal.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.boreumdal.dao.PostDAO;
import com.boreumdal.dao.ReportDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.util.DBUtil;

/**
 * 신고. 지금 그 글을 볼 수 있는 회원만(작성자 제외), 한 글에 한 번.
 * 3건이면 확산 정지, 5건이면 숨김 (MoonRules). 응원과 같이 글 행을 먼저 잠가 동시에 들어온 신고도 정확히 센다.
 */
public class ReportService {

    /** 신고 사유: 코드(DB 저장값) → 화면 글자 */
    public static final Map<String, String> REASONS = new LinkedHashMap<>();
    static {
        REASONS.put("ABUSE", "욕설·비하·혐오");
        REASONS.put("PRIVACY", "개인정보 노출");
        REASONS.put("SPAM", "광고·도배");
        REASONS.put("ETC", "기타 부적절한 내용");
    }

    /** toFeed: 글이 숨겨졌거나 볼 수 없는 글이라 글 화면 대신 피드로 돌아가야 함 */
    public record Result(boolean ok, String message, boolean toFeed) {
    }

    private final PostService postService = new PostService();
    private final PostDAO postDAO = new PostDAO();
    private final ReportDAO reportDAO = new ReportDAO();

    public Result report(Member reporter, long postId, String reason) throws SQLException {
        if (reason == null || !REASONS.containsKey(reason)) return new Result(false, "신고 사유를 골라 주세요.", false);
        PostService.View v = postService.view(postId, reporter);
        if (v == null || !v.canView()) return new Result(false, "볼 수 없는 글이에요.", true);
        if (v.author()) return new Result(false, "내 글은 신고할 수 없어요.", false);

        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try {
                Post p = postDAO.lockForCheer(c, postId);
                if (p == null) {
                    c.rollback();
                    return new Result(false, "없는 글이에요.", false);
                }
                try {
                    reportDAO.insert(c, postId, reporter.getId(), reason);
                } catch (SQLIntegrityConstraintViolationException dup) {
                    c.rollback();
                    return new Result(false, "이미 신고한 글이에요.", false);
                }
                int n = reportDAO.count(c, postId);
                boolean block = n >= MoonRules.REPORT_SPREAD_BLOCK;
                boolean hide = n >= MoonRules.REPORT_HIDE;
                if (block || hide) postDAO.applyReportFlags(c, postId, block, hide);
                c.commit();
                return new Result(true, "신고했어요. 알려 주셔서 고마워요.", hide);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
