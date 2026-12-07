package dicepos.common;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// DB 연결 (④ 박준영)
public class DBUtil {
    static final String URL =
        "jdbc:mysql://localhost:3306/dicepos?serverTimezone=Asia/Seoul&characterEncoding=UTF-8";
    static final String USER = "root";
    static final String PASSWORD = "본인 root 비밀번호";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
