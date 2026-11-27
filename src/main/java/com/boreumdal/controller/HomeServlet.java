package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.FeedService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 동네 피드: 검색(q), 정렬(sort), 단계 필터(stage), 페이지(page) */
@WebServlet("/feed")
public class HomeServlet extends HttpServlet {

    private final FeedService feedService = new FeedService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Member login = (Member) req.getSession().getAttribute("loginUser");
        if (login == null) {                       // 처음 온 사람은 안내가 있는 홈으로
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        if (login.isHasRegion() && login.isHasRegion()) {
            String q = req.getParameter("q");
            if (q != null && q.strip().length() > 50) q = q.strip().substring(0, 50);
            FeedService.Sort sort = FeedService.Sort.of(req.getParameter("sort"));
            int stage = parseInt(req.getParameter("stage"), 0);
            int page = parseInt(req.getParameter("page"), 1);
            try {
                req.setAttribute("feed", feedService.feed(login, q, sort, stage, page));
            } catch (Exception e) {
                throw new ServletException(e);
            }
            req.setAttribute("q", q);
            req.setAttribute("sort", sort.name().toLowerCase());
            req.setAttribute("stage", stage);
        }
        req.getRequestDispatcher("/WEB-INF/views/post/feed.jsp").forward(req, resp);
    }

    private static int parseInt(String s, int def) {
        try { return s == null ? def : Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
