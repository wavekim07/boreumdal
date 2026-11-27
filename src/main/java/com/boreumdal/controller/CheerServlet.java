package com.boreumdal.controller;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.boreumdal.model.Member;
import com.boreumdal.service.CheerService;
import com.google.gson.Gson;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 응원 (Fetch로 POST, JSON 응답). 로그인 필요(LoginFilter /post/*).
 * 단계·점수는 서버가 계산해서 돌려주고, 브라우저는 받은 값으로 달 모양만 바꾼다.
 */
@WebServlet("/post/cheer")
public class CheerServlet extends HttpServlet {

    private final CheerService cheerService = new CheerService();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member login = (Member) req.getSession().getAttribute("loginUser");
        Map<String, Object> body = new LinkedHashMap<>();
        long postId;
        try {
            postId = Long.parseLong(req.getParameter("postId"));
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            write(resp, Map.of("ok", false, "message", "잘못된 요청이에요."));
            return;
        }
        try {
            CheerService.Result r = cheerService.cheer(login.getId(), postId);
            body.put("ok", r.ok());
            body.put("message", r.message());
            if (r.ok()) {
                body.put("stageLevel", r.stage().getLevel());
                body.put("stageLabel", r.stage().getEmoji() + " " + r.stage().getLabel());
                body.put("stageCss", r.stage().getCssClass());
                body.put("rose", r.stage().getLevel() > r.before().getLevel());
                body.put("score", Math.round(r.score() * 100) / 100.0);
                body.put("cheerCount", r.cheerCount());
                body.put("fallIn", r.fallIn());          // 초승달이면 null
                body.put("expireIn", r.expireIn());
                body.put("lowerLabel", r.stage().getLower().getEmoji() + " " + r.stage().getLower().getLabel());
            } else {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
            }
            write(resp, body);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void write(HttpServletResponse resp, Map<String, Object> body) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        resp.getWriter().write(gson.toJson(body));
    }
}
