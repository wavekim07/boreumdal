package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.PostService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 글 하나 보기. 지금 내 동네에 보이지 않는 글은 내용을 보여 주지 않는다. */
@WebServlet("/post/view")
public class PostViewServlet extends HttpServlet {

    private final PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id;
        try {
            id = Long.parseLong(req.getParameter("id"));
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            PostService.View view = postService.view(id, (Member) req.getSession().getAttribute("loginUser"));
            if (view == null || !view.canView()) {
                // 없는 글과 안 보이는 글을 구분하지 않는다 (글 번호로 남의 동네 글을 확인하지 못하게)
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("view", view);
            req.setAttribute("post", view.post());
            req.setAttribute("reasons", com.boreumdal.service.ReportService.REASONS);
            req.getRequestDispatcher("/WEB-INF/views/post/view.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
