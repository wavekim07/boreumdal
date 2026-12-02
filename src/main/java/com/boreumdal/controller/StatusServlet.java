package com.boreumdal.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import com.boreumdal.util.DBUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 설치 확인용: DB 연결과 테이블별 행 수를 보여 준다. */
@WebServlet("/status")
public class StatusServlet extends HttpServlet {

    private static final String[] TABLES = {
        "regions", "region_population", "region_shapes", "members", "posts", "post_reach", "cheers", "comments", "reports"
    };

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, Object> counts = new LinkedHashMap<>();
        try (Connection conn = DBUtil.getConnection(); Statement st = conn.createStatement()) {
            for (String t : TABLES) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + t)) {
                    rs.next();
                    counts.put(t, rs.getLong(1));
                } catch (Exception e) {
                    counts.put(t, "없음");
                }
            }
            request.setAttribute("dbOk", true);
        } catch (Exception e) {
            request.setAttribute("dbOk", false);
            request.setAttribute("dbError", e.getMessage());
        }
        request.setAttribute("counts", counts);
        request.getRequestDispatcher("/WEB-INF/views/status.jsp").forward(request, response);
    }
}
