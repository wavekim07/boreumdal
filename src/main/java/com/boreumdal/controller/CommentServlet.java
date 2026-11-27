package com.boreumdal.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.boreumdal.model.Member;
import com.boreumdal.service.CommentService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 댓글 쓰기·지우기 (POST 폼). 처리 후 글 보기의 댓글 자리로 돌아간다. */
@WebServlet({"/post/comment", "/post/comment/delete"})
public class CommentServlet extends HttpServlet {

    private final CommentService commentService = new CommentService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Member login = (Member) req.getSession().getAttribute("loginUser");
        boolean delete = req.getServletPath().endsWith("/delete");
        long postId = 0;
        String notice = null;
        try {
            if (delete) {
                long commentId = Long.parseLong(req.getParameter("commentId"));
                postId = commentService.postOf(commentId);                    // 실패해도 그 글로 돌아가게 먼저 찾아 둠
                commentService.delete(login, commentId);
            } else {
                postId = Long.parseLong(req.getParameter("postId"));
                commentService.write(login, postId, req.getParameter("content"));
            }
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        } catch (IllegalArgumentException e) {
            notice = e.getMessage();
            if (postId == 0) {
                resp.sendRedirect(req.getContextPath() + "/feed?notice=" + URLEncoder.encode(notice, StandardCharsets.UTF_8));
                return;
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
        String url = req.getContextPath() + "/post/view?id=" + postId
                + (notice == null ? "" : "&notice=" + URLEncoder.encode(notice, StandardCharsets.UTF_8)) + "#comments";
        resp.sendRedirect(url);
    }
}
