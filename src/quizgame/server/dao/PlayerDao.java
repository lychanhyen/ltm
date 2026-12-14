package quizgame.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PlayerDao {

    public int upsert(String nickname) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            String insert = "INSERT INTO players (nickname) VALUES (?) "
                    + "ON DUPLICATE KEY UPDATE nickname = nickname";
            try (PreparedStatement ps = connection.prepareStatement(insert)) {
                ps.setString(1, nickname);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement("SELECT id FROM players WHERE nickname = ?")) {
                ps.setString(1, nickname);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        }
    }
}
