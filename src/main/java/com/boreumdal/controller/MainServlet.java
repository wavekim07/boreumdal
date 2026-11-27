package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.HomeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 홈. 처음 온 사람(로그인 전)에게는 서비스 안내, 로그인한 사람에게는 "지금 내 동네 하늘" 요약.
 * 주소: /home (사이트 첫 주소 / 는 index.jsp 가 이리로 보냄)
 */
@WebServlet("/home")
public class MainServlet extends HttpServlet {

    private final HomeService homeService = new HomeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        if (login != null && login.isHasRegion()) {
            try {
                req.setAttribute("home", homeService.home(login));
            } catch (Exception e) {
                throw new ServletException(e);
            }
        }
        req.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(req, resp);
    }
}
