package com.boreumdal.controller;

import java.io.IOException;

import com.boreumdal.dao.MemberDAO;
import com.boreumdal.dao.RegionDAO;
import com.boreumdal.model.Member;
import com.boreumdal.model.Region;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 내 동네 설정: 검색(GET ?q=) → 선택(POST regionCode) */
@WebServlet("/me/region")
public class RegionServlet extends HttpServlet {

    private static final int LIMIT = 30;
    private final RegionDAO regionDAO = new RegionDAO();
    private final MemberDAO memberDAO = new MemberDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String q = req.getParameter("q");
        try {
            if (q != null && !q.isBlank()) {
                if (q.strip().length() < 2) {
                    req.setAttribute("error", "두 글자 이상 입력해 주세요.");
                } else {
                    req.setAttribute("results", regionDAO.search(q, LIMIT));
                    req.setAttribute("limit", LIMIT);
                }
            }
            req.setAttribute("q", q);
            req.getRequestDispatcher("/WEB-INF/views/me/region.jsp").forward(req, resp);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        try {
            Region region = regionDAO.findWithPopulation(req.getParameter("regionCode"));
            if (region == null) {
                req.setAttribute("error", "선택할 수 없는 동네입니다. 다시 검색해 주세요.");
                req.getRequestDispatcher("/WEB-INF/views/me/region.jsp").forward(req, resp);
                return;
            }
            memberDAO.updateRegion(login.getId(), region.getRegionCode());
            login.setRegionCode(region.getRegionCode());
            login.setRegionName(region.getFullName());
            // 바뀐 시각은 DB 시각(NOW())으로 저장했으므로 DB에서 다시 읽어 세션에 맞춘다
            Member fresh = memberDAO.findById(login.getId());
            if (fresh != null) login.setRegionUpdatedAt(fresh.getRegionUpdatedAt());
            resp.sendRedirect(req.getContextPath() + "/home");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
