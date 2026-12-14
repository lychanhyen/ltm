package quizgame.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import quizgame.server.game.Question;

public class QuestionDao {

    public List<Question> findAll() throws SQLException {
        String sql = "SELECT * FROM questions WHERE is_active = 1 ORDER BY id";
        List<Question> result = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    public Question findById(int id) throws SQLException {
        String sql = "SELECT * FROM questions WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void save(Question question) throws SQLException {
        if (question.id == 0) {
            String sql = "INSERT INTO questions (content, option_a, option_b, option_c, option_d, correct_option, topic) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection connection = Database.getConnection();
                 PreparedStatement ps = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                bind(ps, question);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        question.id = keys.getInt(1);
                    }
                }
            }
        } else {
            String sql = "UPDATE questions SET content = ?, option_a = ?, option_b = ?, option_c = ?, "
                    + "option_d = ?, correct_option = ?, topic = ? WHERE id = ?";
            try (Connection connection = Database.getConnection();
                 PreparedStatement ps = connection.prepareStatement(sql)) {
                bind(ps, question);
                ps.setInt(8, question.id);
                ps.executeUpdate();
            }
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement("UPDATE questions SET is_active = 0 WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Question question) throws SQLException {
        ps.setString(1, question.content);
        ps.setString(2, question.options[0]);
        ps.setString(3, question.options[1]);
        ps.setString(4, question.options[2]);
        ps.setString(5, question.options[3]);
        ps.setString(6, question.correctLetter());
        ps.setString(7, question.topic);
    }

    private Question map(ResultSet rs) throws SQLException {
        Question question = new Question();
        question.id = rs.getInt("id");
        question.content = rs.getString("content");
        question.topic = rs.getString("topic");
        question.options[0] = rs.getString("option_a");
        question.options[1] = rs.getString("option_b");
        question.options[2] = rs.getString("option_c");
        question.options[3] = rs.getString("option_d");
        String correct = rs.getString("correct_option");
        int index = correct == null || correct.isEmpty() ? 0 : correct.charAt(0) - 'A';
        question.correctIndex = Math.max(0, Math.min(3, index));
        return question;
    }
}
