package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.service.AuthService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/signup")
public class SignupServlet extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/auth/signup.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String userId = req.getParameter("userId");
        String nickname = req.getParameter("nickname");
        try {
            String error = authService.signup(userId, req.getParameter("password"),
                    req.getParameter("passwordConfirm"), nickname);
            if (error != null) {
                req.setAttribute("error", error);
                req.setAttribute("userId", userId);
                req.setAttribute("nickname", nickname);
                req.getRequestDispatcher("/WEB-INF/views/auth/signup.jsp").forward(req, resp);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/login?joined=1");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
