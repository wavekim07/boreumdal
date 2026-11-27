package com.boreumdal.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.boreumdal.model.Member;
import com.boreumdal.service.ReportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 신고 (POST 폼). 처리 후 글 보기로 돌아가 결과 문구를 보여 준다. 숨겨졌으면 피드로. */
@WebServlet("/post/report")
public class ReportServlet extends HttpServlet {

    private final ReportService reportService = new ReportService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        long postId;
        try {
            postId = Long.parseLong(req.getParameter("postId"));
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            ReportService.Result r = reportService.report(login, postId, req.getParameter("reason"));
            String msg = URLEncoder.encode(r.message(), StandardCharsets.UTF_8);
            if (r.toFeed()) {
                resp.sendRedirect(req.getContextPath() + "/feed?notice=" + msg);
            } else {
                resp.sendRedirect(req.getContextPath() + "/post/view?id=" + postId + "&notice=" + msg);
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
