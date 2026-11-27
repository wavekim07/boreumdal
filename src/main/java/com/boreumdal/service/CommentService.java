package com.boreumdal.service;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CommentDAO;
import com.boreumdal.model.Comment;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;

/**
 * 댓글. 익명 커뮤니티라 닉네임 대신 글 안에서만 쓰는 이름을 붙인다:
 * 글쓴이는 "글쓴이", 나머지는 처음 댓글을 단 순서대로 "이웃 1", "이웃 2"…
 * 같은 사람은 그 글 안에서 늘 같은 번호라 대화 흐름을 알 수 있고, 다른 글과는 연결되지 않는다.
 * 댓글은 응원 점수에 들어가지 않는다 (달의 밝기는 응원으로만 정해진다).
 */
public class CommentService {

    public static final int MAX_LENGTH = 300;

    private final CommentDAO commentDAO = new CommentDAO();
    private final PostService postService = new PostService();

    /** 글 보기 화면용 목록. 이름 붙이기는 지운 댓글까지 포함해 계산한다(지워도 번호가 바뀌지 않게). */
    public List<Comment> list(Post post, Member viewer) throws SQLException {
        List<Comment> list = commentDAO.findByPost(post.getId());
        Map<Long, Integer> numbers = new HashMap<>();
        for (Comment c : list) {
            boolean byAuthor = c.getMemberId() == post.getMemberId();
            c.setByAuthor(byAuthor);
            c.setMine(viewer != null && viewer.getId() == c.getMemberId());
            c.setAlias(byAuthor ? "글쓴이" : "이웃 " + numbers.computeIfAbsent(c.getMemberId(), k -> numbers.size() + 1));
            if (c.isDeleted()) c.setContent(null);                       // 지운 내용은 화면에 넘기지 않음
        }
        return list;
    }

    /** 댓글 쓰기 가능 여부. 가능하면 null, 아니면 이유 */
    public static String blockedReason(PostService.View v, Member viewer) {
        if (viewer == null) return "로그인하면 댓글을 쓸 수 있어요.";
        Post p = v.post();
        if (p.isExpired()) return "저문 달에는 댓글을 쓸 수 없어요.";
        if (p.isHidden()) return "숨겨진 글에는 댓글을 쓸 수 없어요.";
        return null;
    }

    /** @throws IllegalArgumentException 화면에 보여 줄 이유 */
    public void write(Member viewer, long postId, String content) throws SQLException {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) throw new IllegalArgumentException("댓글 내용을 입력해 주세요.");
        if (text.codePointCount(0, text.length()) > MAX_LENGTH) {
            throw new IllegalArgumentException("댓글은 " + MAX_LENGTH + "자까지 쓸 수 있어요.");
        }
        PostService.View v = postService.view(postId, viewer);          // 지금 이 사람에게 보이는 글인지 다시 확인
        if (v == null || !v.canView()) throw new IllegalArgumentException("볼 수 없는 글이에요.");
        String blocked = blockedReason(v, viewer);
        if (blocked != null) throw new IllegalArgumentException(blocked);
        commentDAO.insert(postId, viewer.getId(), text);
    }

    /** 댓글이 달린 글 번호 (없는 댓글이면 0) */
    public long postOf(long commentId) throws SQLException {
        Comment c = commentDAO.findById(commentId);
        return c == null ? 0 : c.getPostId();
    }

    /** 내 댓글 지우기. @return 댓글이 달린 글 번호 */
    public long delete(Member viewer, long commentId) throws SQLException {
        Comment c = commentDAO.findById(commentId);
        if (c == null || c.getMemberId() != viewer.getId()) throw new IllegalArgumentException("내 댓글만 지울 수 있어요.");
        commentDAO.markDeleted(commentId, viewer.getId());
        return c.getPostId();
    }
}
