package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.dao.PostDAO;
import com.boreumdal.model.Member;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 왼쪽 메뉴의 "내 달 보관함" 옆 숫자: 보관함을 마지막으로 본 뒤 더 높이 차오른 내 달 수.
 * 화면 요청(Servlet)마다 COUNT 한 번. 그림·CSS·JS 요청에는 하지 않는다.
 */
@WebFilter("/*")
public class NavFilter extends HttpFilter {

    private final PostDAO postDAO = new PostDAO();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getServletPath();
        HttpSession session = req.getSession(false);
        Object login = session == null ? null : session.getAttribute("loginUser");
        if (login instanceof Member m && !path.startsWith("/assets/") && "GET".equals(req.getMethod())) {
            try {
                req.setAttribute("risenCount", postDAO.countRisenUnseen(m.getId()));
            } catch (java.sql.SQLException e) {
                req.setAttribute("risenCount", 0);   // 알림 숫자 때문에 화면 전체가 실패하지 않게
            }
        }
        chain.doFilter(req, resp);
    }
}
