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
import quizgame.common.dto.PlayerInfo;
import quizgame.common.dto.RoomState;

public class WaitingPanel extends JPanel {

    private final MainFrame frame;
    private final JLabel codeLabel = UiTheme.label("------", new Font("Consolas", Font.BOLD, 40), UiTheme.CYAN);
    private final JLabel hostLabel = UiTheme.label("", UiTheme.SMALL, UiTheme.MUTED);
    private final JLabel hintLabel = UiTheme.label("", UiTheme.SMALL, UiTheme.YELLOW);
    private final JPanel playerBox = new JPanel();
    private final RoundButton startButton = new RoundButton("BẮT ĐẦU TRẬN", UiTheme.GREEN);

    public WaitingPanel(MainFrame frame) {
        this.frame = frame;
        setBackground(UiTheme.BG);
        setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setBackground(UiTheme.CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 34, 26, 34));
        card.setMaximumSize(new Dimension(560, 520));

        JLabel title = UiTheme.label("PHÒNG CHỜ", UiTheme.HEADING, UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        codeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        hostLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        playerBox.setOpaque(false);
        playerBox.setLayout(new BoxLayout(playerBox, BoxLayout.Y_AXIS));
        playerBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        startButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        startButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        startButton.addActionListener(e -> frame.client().send(quizgame.common.MessageType.START_GAME, null));

        RoundButton leaveButton = new RoundButton("RỜI PHÒNG", UiTheme.CARD2);
        leaveButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        leaveButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        leaveButton.addActionListener(e -> frame.leaveRoom());

        card.add(title);
        card.add(Box.createVerticalStrut(2));
        card.add(UiTheme.label("Chia sẻ mã này cho người chơi khác", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(6));
        card.add(codeLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(hostLabel);
        card.add(Box.createVerticalStrut(18));
        card.add(UiTheme.label("Người chơi trong phòng", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(8));
        card.add(playerBox);
        card.add(Box.createVerticalStrut(14));
        card.add(hintLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(startButton);
        card.add(Box.createVerticalStrut(10));
        card.add(leaveButton);

        add(card);
    }

    public void update(RoomState room, String me) {
        if (room == null) {
            return;
        }
        codeLabel.setText(room.code);
        hostLabel.setText("Chủ phòng: " + room.host);
        playerBox.removeAll();
        for (PlayerInfo player : room.players) {
            String suffix = player.host ? "   (chủ phòng)" : "";
            JLabel row = UiTheme.label("●  " + player.nickname + suffix, UiTheme.BODY,
                    player.nickname.equals(me) ? UiTheme.CYAN : UiTheme.TEXT);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            playerBox.add(row);
            playerBox.add(Box.createVerticalStrut(6));
        }
        playerBox.revalidate();
        playerBox.repaint();

        boolean host = room.host.equals(me);
        startButton.setEnabled(host && room.players.size() >= 2);
        if (!host) {
            hintLabel.setText("Đang chờ chủ phòng bắt đầu...");
        } else if (room.players.size() < 2) {
            hintLabel.setText("Cần ít nhất 2 người chơi để bắt đầu");
        } else {
            hintLabel.setText("Sẵn sàng! Bấm BẮT ĐẦU TRẬN (" + room.players.size() + "/5 người)");
        }
    }
}
