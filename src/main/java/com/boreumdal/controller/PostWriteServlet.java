package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.PostService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 글쓰기: GET 폼, POST 저장 후 글 보기로 이동 (로그인 필요: LoginFilter /post/*) */
@WebServlet("/post/write")
public class PostWriteServlet extends HttpServlet {

    private final PostService postService = new PostService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("maxLength", PostService.MAX_LENGTH);
        req.getRequestDispatcher("/WEB-INF/views/post/write.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Member login = (Member) req.getSession().getAttribute("loginUser");
        String content = req.getParameter("content");
        try {
            long id = postService.write(login, content);
            resp.sendRedirect(req.getContextPath() + "/post/view?id=" + id + "&new=1");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("content", content);
            doGet(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
