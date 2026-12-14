package quizgame.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JProgressBar;

import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.MessageType;
import quizgame.common.dto.QuestionResult;
import quizgame.common.dto.QuestionView;
import quizgame.common.dto.ScoreEntry;

public class QuizPanel extends JPanel {

    private final MainFrame frame;
    private final JLabel indexLabel = UiTheme.label("CÂU 0 / 0", UiTheme.BOLD, UiTheme.MUTED);
    private final JLabel scoreLabel = UiTheme.label("Điểm: 0", UiTheme.BOLD, UiTheme.TEXT);
    private final JLabel timerLabel = UiTheme.label("--", new Font("Consolas", Font.BOLD, 18), UiTheme.CYAN);
    private final JProgressBar timerBar = new JProgressBar();
    private final JLabel questionLabel = UiTheme.label("", UiTheme.QUESTION, UiTheme.TEXT);
    private final RoundButton[] options = new RoundButton[4];
    private final JLabel statusLabel = UiTheme.label(" ", UiTheme.SMALL, UiTheme.MUTED);
    private final javax.swing.Timer countdown = new javax.swing.Timer(1000, e -> tick());

    private int currentIndex;
    private String chosen;
    private int score;

    public QuizPanel(MainFrame frame) {
        this.frame = frame;
        setBackground(UiTheme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(22, 30, 18, 30));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(indexLabel, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        right.add(scoreLabel);
        right.add(timerLabel);
        header.add(right, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        timerBar.setValue(0);
        timerBar.setMaximum(15);
        timerBar.setPreferredSize(new Dimension(100, 8));
        timerBar.setForeground(UiTheme.CYAN);
        timerBar.setBackground(new Color(0x2A2A44));
        timerBar.setBorderPainted(false);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(timerBar, BorderLayout.NORTH);
        questionLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 6, 0));
        top.add(questionLabel, BorderLayout.CENTER);
        center.add(top, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 14));
        grid.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            char letter = (char) ('A' + i);
            RoundButton button = new RoundButton(letter + ".", UiTheme.CARD2);
            button.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            button.setPreferredSize(new Dimension(400, 80));
            button.addActionListener(e -> answer(letter));
            options[i] = button;
            grid.add(button);
        }
        center.add(grid, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
        add(statusLabel, BorderLayout.SOUTH);
    }

    public void start(int total, int seconds) {
        score = 0;
        chosen = null;
        currentIndex = 0;
        scoreLabel.setText("Điểm: 0");
        indexLabel.setText("CÂU 0 / " + total);
        statusLabel.setText("Trận đấu bắt đầu!");
        statusLabel.setForeground(UiTheme.MUTED);
        timerBar.setMaximum(Math.max(1, seconds));
        timerBar.setValue(0);
        countdown.stop();
        for (RoundButton button : options) {
            button.setEnabled(false);
            button.setBase(UiTheme.CARD2);
        }
    }

    public void showQuestion(QuestionView question) {
        currentIndex = question.index;
        chosen = null;
        indexLabel.setText("CÂU " + question.index + " / " + question.total);
        questionLabel.setText("<html><div style='width:860px'>" + esc(question.content) + "</div></html>");
        for (int i = 0; i < 4; i++) {
            String letter = String.valueOf((char) ('A' + i));
            String text = question.options.length > i ? question.options[i] : "";
            options[i].setText("<html><div style='width:370px;text-align:left'>" + letter + ". "
                    + esc(text) + "</div></html>");
            options[i].setBase(UiTheme.CARD2);
            options[i].setEnabled(true);
        }
        statusLabel.setText("Chọn một đáp án - mỗi câu chỉ được trả lời một lần");
        statusLabel.setForeground(UiTheme.MUTED);

        timerBar.setMaximum(Math.max(1, question.seconds));
        timerBar.setValue(question.seconds);
        timerLabel.setText(question.seconds + "s");
        countdown.restart();
    }

    public void markAnswered(String option) {
        chosen = option;
        for (RoundButton button : options) {
            button.setEnabled(false);
        }
        statusLabel.setText("Đã ghi nhận đáp án " + option + " - chờ công bố kết quả");
        statusLabel.setForeground(UiTheme.CYAN);
        countdown.stop();
    }

    public void showResult(QuestionResult result) {
        countdown.stop();
        for (int i = 0; i < 4; i++) {
            String letter = String.valueOf((char) ('A' + i));
            if (letter.equals(result.correctOption)) {
                options[i].setBase(UiTheme.GREEN);
            } else if (letter.equals(chosen)) {
                options[i].setBase(UiTheme.RED);
            }
            options[i].setEnabled(false);
        }
        for (ScoreEntry entry : result.scores) {
            if (entry.nickname.equals(frame.nickname())) {
                score = entry.score;
            }
        }
        scoreLabel.setText("Điểm: " + score);
        statusLabel.setText("Đáp án đúng: " + result.correctOption
                + (result.allAnswered ? "  (tất cả đã trả lời)" : "  (hết thời gian)"));
        statusLabel.setForeground(UiTheme.YELLOW);
        timerBar.setValue(0);
        timerLabel.setText("0s");
    }

    private void answer(char letter) {
        if (chosen != null) {
            return;
        }
        chosen = String.valueOf(letter);
        frame.client().send(MessageType.ANSWER, Map.of("index", currentIndex, "option", chosen));
        for (RoundButton button : options) {
            button.setEnabled(false);
        }
        statusLabel.setText("Đã gửi đáp án " + chosen + " - đang chờ server xác nhận");
        statusLabel.setForeground(UiTheme.CYAN);
    }

    private void tick() {
        int left = Math.max(0, timerBar.getValue() - 1);
        timerBar.setValue(left);
        timerLabel.setText(left + "s");
        if (left <= 0) {
            countdown.stop();
            if (chosen == null) {
                statusLabel.setText("Hết giờ! Bạn không trả lời câu này.");
                statusLabel.setForeground(UiTheme.RED);
            }
        }
    }

    private String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
