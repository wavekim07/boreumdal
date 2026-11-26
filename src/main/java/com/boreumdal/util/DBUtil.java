package com.boreumdal.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DB 연결. 접속 정보는 src/main/resources/db.properties 에서 읽는다.
 * (수업 MyDiary는 코드에 직접 적었지만, 비밀번호가 GitHub에 올라가지 않도록 파일로 분리)
 */
public class DBUtil {

    private static Properties props;

    private DBUtil() {
    }

    public static Connection getConnection() throws SQLException {
        Properties p = load();
        return DriverManager.getConnection(
                p.getProperty("db.url"), p.getProperty("db.user"), p.getProperty("db.password", ""));
    }

    private static synchronized Properties load() throws SQLException {
        if (props != null) return props;
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new SQLException(
                    "db.properties 가 없습니다. src/main/resources/db.properties.example 을 복사해 만들어 주세요.");
            }
            Properties p = new Properties();
            p.load(in);
            Class.forName("com.mysql.cj.jdbc.Driver");
            props = p;
            return p;
        } catch (IOException | ClassNotFoundException e) {
            throw new SQLException("DB 설정을 읽지 못했습니다.", e);
        }
    }
}
