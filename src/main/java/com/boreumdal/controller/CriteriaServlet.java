package com.boreumdal.controller;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.boreumdal.dao.CheerDAO;
import com.boreumdal.dao.PostDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Post;
import com.boreumdal.service.MoonState;
import com.boreumdal.service.PostService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 달빛이 닿는 곳: 내 글 하나를 골라 단계별로 보이는 동·인구, 응원할 수 있는 이웃, 다음 단계까지 필요한 점수를 본다.
 * (글 보기 화면에서는 간단한 단계 그림만 보여 주고, 자세한 숫자는 글쓴이만 여기서 본다)
 */
@WebServlet("/me/criteria")
public class CriteriaServlet extends HttpServlet {

    private static final int DAYS = 90;
    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();
    private final PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member me = (Member) req.getSession().getAttribute("loginUser");
        try {
            LocalDateTime now = cheerDAO.now();
            List<Post> posts = postDAO.findCreatedBetween(now.minusDays(DAYS), now.plusSeconds(1), me.getId());
            List<Long> ids = new ArrayList<>();
            for (Post p : posts) ids.add(p.getId());
            Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
            for (Post p : posts) MoonState.apply(p, cheers.getOrDefault(p.getId(), List.of()), now);

            long id = 0;
            try { id = Long.parseLong(req.getParameter("id")); } catch (NumberFormatException e) { /* 기본: 지금 떠 있는 최근 글 */ }
            if (!ids.contains(id)) {
                id = 0;
                for (Post p : posts) if (!p.isExpired()) { id = p.getId(); break; }   // 최신순
                if (id == 0 && !posts.isEmpty()) id = posts.get(0).getId();
            }
            if (id != 0) {
                PostService.View view = postService.view(id, me);
                req.setAttribute("view", view);
                req.setAttribute("post", view.post());
            }
            req.setAttribute("posts", posts);
            req.getRequestDispatcher("/WEB-INF/views/me/criteria.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
