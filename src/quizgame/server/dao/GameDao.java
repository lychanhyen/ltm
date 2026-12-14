package quizgame.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import quizgame.common.dto.PlayerStat;
import quizgame.common.dto.ScoreEntry;

public class GameDao {

    public int createGame(String roomCode, int totalQuestions, int playerCount) throws SQLException {
        String sql = "INSERT INTO games (room_code, total_questions, player_count, started_at) "
                + "VALUES (?, ?, ?, NOW())";
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, roomCode);
            ps.setInt(2, totalQuestions);
            ps.setInt(3, playerCount);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void endGame(int gameId, int playerCount, List<ScoreEntry> ranking) throws SQLException {
        if (gameId <= 0) {
            return;
        }
        try (Connection connection = Database.getConnection()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE games SET ended_at = NOW(), player_count = ? WHERE id = ?")) {
                ps.setInt(1, playerCount);
                ps.setInt(2, gameId);
                ps.executeUpdate();
            }
            String sql = "INSERT INTO game_players (game_id, player_id, total_score, final_rank) "
                    + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                    + "total_score = VALUES(total_score), final_rank = VALUES(final_rank)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                int rank = 0;
                for (ScoreEntry entry : ranking) {
                    rank++;
                    if (entry.playerId <= 0) {
                        continue;
                    }
                    ps.setInt(1, gameId);
                    ps.setInt(2, entry.playerId);
                    ps.setInt(3, entry.score);
                    ps.setInt(4, rank);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    public void saveAnswer(int gameId, int playerId, int questionId, int questionIndex,
                           String chosenOption, boolean correct, int answeredMs) throws SQLException {
        if (gameId <= 0 || playerId <= 0) {
            return;
        }
        String sql = "INSERT INTO player_answers (game_id, player_id, question_id, question_index, "
                + "chosen_option, is_correct, answered_ms) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE chosen_option = VALUES(chosen_option), "
                + "is_correct = VALUES(is_correct), answered_ms = VALUES(answered_ms)";
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, gameId);
            ps.setInt(2, playerId);
            if (questionId <= 0) {
                // Câu hỏi dự phòng (không có trong bảng questions) -> lưu NULL thay vì 0
                // để không vi phạm khóa ngoại và không làm mất đáp án.
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, questionId);
            }
            ps.setInt(4, questionIndex);
            if (chosenOption == null) {
                ps.setNull(5, Types.CHAR);
            } else {
                ps.setString(5, chosenOption);
            }
            ps.setInt(6, correct ? 1 : 0);
            ps.setInt(7, answeredMs);
            ps.executeUpdate();
        }
    }

    public int totalGames() throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM games WHERE ended_at IS NOT NULL");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int bestScore() throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT COALESCE(MAX(total_score), 0) FROM game_players");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<PlayerStat> topPlayers(int limit) throws SQLException {
        String sql = "SELECT p.nickname, SUM(gp.total_score) AS total, COUNT(*) AS games "
                + "FROM game_players gp JOIN players p ON p.id = gp.player_id "
                + "GROUP BY p.id, p.nickname ORDER BY total DESC LIMIT ?";
        List<PlayerStat> result = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new PlayerStat(rs.getString("nickname"), rs.getInt("total"), rs.getInt("games")));
                }
            }
        }
        return result;
    }

    public List<String[]> recentGames(int limit) throws SQLException {
        String sql = "SELECT g.room_code, g.player_count, g.ended_at, p.nickname, gp.total_score "
                + "FROM games g "
                + "LEFT JOIN game_players gp ON gp.game_id = g.id AND gp.final_rank = 1 "
                + "LEFT JOIN players p ON p.id = gp.player_id "
                + "ORDER BY g.id DESC LIMIT ?";
        List<String[]> result = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new String[] {
                            rs.getString("room_code"),
                            String.valueOf(rs.getInt("player_count")),
                            String.valueOf(rs.getTimestamp("ended_at")),
                            rs.getString("nickname") == null ? "-" : rs.getString("nickname"),
                            String.valueOf(rs.getInt("total_score"))
                    });
                }
            }
        }
        return result;
    }
}
