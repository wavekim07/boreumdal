package com.boreumdal.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.boreumdal.dao.PostDAO;
import com.boreumdal.model.Member;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 내 글 지우기 (POST 폼, 로그인 필요 - LoginFilter 의 /post/*).
 * 글쓴이 본인만 지울 수 있고, 지운 글은 피드·지도·보관함·이달의 달 어디에도 보이지 않는다.
 */
@WebServlet("/post/delete")
public class PostDeleteServlet extends HttpServlet {

    private final PostDAO postDAO = new PostDAO();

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
            boolean ok = postDAO.softDelete(postId, login.getId());
            if (!ok) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "지울 수 없는 글이에요.");
                return;
            }
            String msg = URLEncoder.encode("달을 지웠어요. 이제 어디에도 보이지 않아요.", StandardCharsets.UTF_8);
            resp.sendRedirect(req.getContextPath() + "/me/posts?notice=" + msg);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
