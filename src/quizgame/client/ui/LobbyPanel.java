package quizgame.client.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.MessageType;

public class LobbyPanel extends JPanel {

    private final MainFrame frame;
    private final JLabel greeting = UiTheme.label("Xin chào", UiTheme.HEADING, UiTheme.TEXT);
    private final JTextField codeField = UiTheme.field("");

    public LobbyPanel(MainFrame frame) {
        this.frame = frame;
        setBackground(UiTheme.BG);
        setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setBackground(UiTheme.CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));
        card.setMaximumSize(new Dimension(520, 460));

        greeting.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundButton createButton = new RoundButton("TẠO PHÒNG MỚI", UiTheme.ACCENT);
        createButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        createButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        createButton.addActionListener(e -> frame.client().send(MessageType.CREATE_ROOM, null));

        codeField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        codeField.setAlignmentX(Component.LEFT_ALIGNMENT);
        codeField.setHorizontalAlignment(JTextField.CENTER);
        codeField.setFont(new java.awt.Font("Consolas", java.awt.Font.BOLD, 22));

        RoundButton joinButton = new RoundButton("VÀO PHÒNG BẰNG MÃ", UiTheme.CARD2);
        joinButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        joinButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        joinButton.addActionListener(e -> join());

        RoundButton statsButton = new RoundButton("XEM BẢNG XẾP HẠNG TỔNG", UiTheme.CARD2);
        statsButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        statsButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        statsButton.addActionListener(e -> new StatsDialog(frame).setVisible(true));

        card.add(greeting);
        card.add(Box.createVerticalStrut(4));
        card.add(UiTheme.label("Bạn có thể tạo phòng riêng hoặc tham gia bằng mã 6 ký tự", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(22));
        card.add(createButton);
        card.add(Box.createVerticalStrut(20));
        card.add(UiTheme.label("Mã phòng", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(6));
        card.add(codeField);
        card.add(Box.createVerticalStrut(12));
        card.add(joinButton);
        card.add(Box.createVerticalStrut(22));
        card.add(statsButton);

        add(card);
    }

    public void setNickname(String nickname) {
        greeting.setText("Xin chào, " + nickname + "!");
    }

    private void join() {
        String code = codeField.getText().trim().toUpperCase();
        if (code.length() != 6) {
            frame.status("Mã phòng phải có 6 ký tự", UiTheme.RED);
            return;
        }
        frame.client().send(MessageType.JOIN_ROOM, Map.of("code", code));
    }
}
