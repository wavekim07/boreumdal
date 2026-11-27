package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.StatsService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 이달의 달: period=week(기본) / month */
@WebServlet("/ranking")
public class RankingServlet extends HttpServlet {

    private final StatsService statsService = new StatsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        try {
            req.setAttribute("stats", statsService.stats(StatsService.Period.of(req.getParameter("period")), login));
            req.getRequestDispatcher("/WEB-INF/views/stats/ranking.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
