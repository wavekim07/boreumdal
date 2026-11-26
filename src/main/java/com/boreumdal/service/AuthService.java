package com.boreumdal.service;

import java.sql.SQLException;

import org.mindrot.jbcrypt.BCrypt;

import com.boreumdal.dao.MemberDAO;
import com.boreumdal.model.Member;

/** 회원가입·로그인 규칙. 비밀번호는 jBCrypt 해시로만 저장한다. */
public class AuthService {

    private final MemberDAO memberDAO = new MemberDAO();

    /** 입력 검사 결과. 문제가 없으면 null */
    public static String validateSignup(String userId, String password, String passwordConfirm, String nickname) {
        if (userId == null || !userId.matches("[a-zA-Z0-9_]{4,20}")) {
            return "아이디는 영문·숫자·밑줄 4~20자로 입력해 주세요.";
        }
        if (password == null || password.length() < 8 || password.length() > 64) {
            return "비밀번호는 8~64자로 입력해 주세요.";
        }
        if (!password.equals(passwordConfirm)) {
            return "비밀번호 확인이 일치하지 않습니다.";
        }
        if (nickname == null || nickname.isBlank() || nickname.strip().length() < 2 || nickname.strip().length() > 12) {
            return "닉네임은 2~12자로 입력해 주세요.";
        }
        return null;
    }

    /** @return 오류 메시지, 성공하면 null */
    public String signup(String userId, String password, String passwordConfirm, String nickname) throws SQLException {
        String error = validateSignup(userId, password, passwordConfirm, nickname);
        if (error != null) return error;
        if (memberDAO.existsUserId(userId)) return "이미 사용 중인 아이디입니다.";
        memberDAO.insert(userId, BCrypt.hashpw(password, BCrypt.gensalt()), nickname.strip());
        return null;
    }

    /** 아이디·비밀번호가 맞으면 회원, 아니면 null */
    public Member login(String userId, String password) throws SQLException {
        if (userId == null || password == null) return null;
        Member m = memberDAO.findByUserId(userId);
        if (m == null || !BCrypt.checkpw(password, m.getPasswordHash())) return null;
        m.setPasswordHash(null);   // 세션에 해시를 들고 다니지 않음
        return m;
    }
}
