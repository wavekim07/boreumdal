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

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 내 달 보관함: 내가 띄운 달(저문 달 포함)과 내가 응원한 달.
 * 마지막으로 본 뒤 더 높이 차오른 내 달에는 "새로 차오름"을 붙이고, 이 화면을 열면 확인한 것으로 기록한다.
 */
@WebServlet("/me/posts")
public class ArchiveServlet extends HttpServlet {

    private static final int DAYS = 90;
    private final PostDAO postDAO = new PostDAO();
    private final CheerDAO cheerDAO = new CheerDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member me = (Member) req.getSession().getAttribute("loginUser");
        boolean cheeredTab = "cheered".equals(req.getParameter("tab"));
        try {
            LocalDateTime now = cheerDAO.now();
            List<Post> posts = cheeredTab
                    ? postDAO.findCheeredBy(me.getId(), 50)
                    : postDAO.findCreatedBetween(now.minusDays(DAYS), now.plusSeconds(1), me.getId());
            List<Long> ids = new ArrayList<>();
            for (Post p : posts) ids.add(p.getId());
            Map<Long, List<LocalDateTime>> cheers = cheerDAO.findTimesByPosts(ids);
            int risen = 0;
            int[] journey = new int[5];     // 내 달의 여정: [k] = k단계(1 초승달 ~ 4 보름달) 이상까지 차오른 내 달 수
            for (Post p : posts) {
                MoonState.apply(p, cheers.getOrDefault(p.getId(), List.of()), now);
                if (!cheeredTab && p.isNewlyRisen()) risen++;
                for (int k = 1; k <= Math.min(4, p.getMaxStage()); k++) journey[k]++;
            }
            if (!cheeredTab) {
                int[] percent = new int[5];
                for (int k = 1; k <= 4; k++) percent[k] = posts.isEmpty() ? 0 : Math.round(journey[k] * 100f / posts.size());
                req.setAttribute("journey", journey);
                req.setAttribute("journeyPercent", percent);
            }
            if (!cheeredTab && risen > 0) postDAO.markOwnerSeen(me.getId());   // 이번에 보여 줬으니 확인한 것으로
            req.setAttribute("posts", posts);
            req.setAttribute("tab", cheeredTab ? "cheered" : "mine");
            req.setAttribute("risen", risen);
            req.setAttribute("risenCount", 0);    // 메뉴 표시는 이미 확인했으므로 0
            req.getRequestDispatcher("/WEB-INF/views/me/archive.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
