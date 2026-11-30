package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.model.Member;
import com.boreumdal.service.MapService;
import com.boreumdal.service.StatsService;
import com.google.gson.Gson;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 마음 지도. view=nation(전국, 기본) / local(우리 동네, 로그인 + 동네 설정 필요) */
@WebServlet("/map")
public class MapServlet extends HttpServlet {

    private final MapService mapService = new MapService();
    private final StatsService statsService = new StatsService();
    private final Gson gson = new Gson();   // 기본 설정이 < > & 를 < 등으로 바꿔 <script> 안에 넣어도 안전

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        boolean local = "local".equals(req.getParameter("view"));
        try {
            MapService.MapData data = null;
            if (local) {
                data = mapService.local(login);
                if (data == null) req.setAttribute("localUnavailable", login == null ? "login" : "region");
            } else {
                data = mapService.nation();
                req.setAttribute("bySido", statsService.bySido(StatsService.Period.MONTH));
            }
            req.setAttribute("view", local ? "local" : "nation");
            req.setAttribute("map", data);
            if (data != null) req.setAttribute("areasJson", gson.toJson(data.areas()));
            req.getRequestDispatcher("/WEB-INF/views/map/map.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
