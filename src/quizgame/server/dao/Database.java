package quizgame.server.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {

    public static final String URL = "jdbc:mysql://localhost:3306/quiz_game"
            + "?useUnicode=true&characterEncoding=UTF-8&useSSL=false"
            + "&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh";
    public static final String USER = "root";
    public static final String PASSWORD = "";

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void check() throws SQLException {
        try (Connection connection = getConnection()) {
            if (!connection.isValid(3)) {
                throw new SQLException("Kết nối không hợp lệ");
            }
        }
    }
}
