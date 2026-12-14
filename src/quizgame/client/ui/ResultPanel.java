package quizgame.client.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.MessageType;
import quizgame.common.dto.GameResult;
import quizgame.common.dto.ScoreEntry;

public class ResultPanel extends JPanel {

    private final MainFrame frame;
    private final JLabel titleLabel = UiTheme.label("KẾT THÚC TRẬN ĐẤU", UiTheme.HEADING, UiTheme.CYAN);
    private final JLabel myLabel = UiTheme.label("", UiTheme.BOLD, UiTheme.TEXT);
    private final JPanel rankingBox = new JPanel();

    public ResultPanel(MainFrame frame) {
        this.frame = frame;
        setBackground(UiTheme.BG);
        setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setBackground(UiTheme.CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 34, 26, 34));
        card.setMaximumSize(new Dimension(580, 560));

        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        myLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        rankingBox.setOpaque(false);
        rankingBox.setLayout(new BoxLayout(rankingBox, BoxLayout.Y_AXIS));
        rankingBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundButton again = new RoundButton("CHƠI LẠI", UiTheme.ACCENT);
        again.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        again.setAlignmentX(Component.LEFT_ALIGNMENT);
        again.addActionListener(e -> frame.client().send(MessageType.PLAY_AGAIN, null));

        RoundButton leave = new RoundButton("RỜI PHÒNG", UiTheme.CARD2);
        leave.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        leave.setAlignmentX(Component.LEFT_ALIGNMENT);
        leave.addActionListener(e -> frame.leaveRoom());

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(myLabel);
        card.add(Box.createVerticalStrut(18));
        card.add(UiTheme.label("Bảng xếp hạng", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(10));
        card.add(rankingBox);
        card.add(Box.createVerticalStrut(20));
        card.add(again);
        card.add(Box.createVerticalStrut(10));
        card.add(leave);

        add(card);
    }

    public void show(GameResult result, String me) {
        rankingBox.removeAll();
        int total = result.ranking.size();
        for (int i = 0; i < total; i++) {
            ScoreEntry entry = result.ranking.get(i);
            boolean first = i == 0;
            boolean mine = entry.nickname.equals(me);
            String text = (i + 1) + ".   " + entry.nickname + "   —   " + entry.score + " điểm";
            JLabel row = UiTheme.label(text,
                    new Font("Segoe UI", first ? Font.BOLD : Font.PLAIN, first ? 20 : 16),
                    first ? UiTheme.YELLOW : (mine ? UiTheme.CYAN : UiTheme.TEXT));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            rankingBox.add(row);
            rankingBox.add(Box.createVerticalStrut(8));
        }
        for (int i = 0; i < total; i++) {
            if (result.ranking.get(i).nickname.equals(me)) {
                myLabel.setText("Bạn xếp hạng " + (i + 1) + " / " + total);
            }
        }
        rankingBox.revalidate();
        rankingBox.repaint();
    }
}
