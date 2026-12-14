package quizgame.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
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
import javax.swing.SwingUtilities;

import quizgame.client.ServerFinder;
import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.MessageType;

public class ConnectPanel extends JPanel {

    private final MainFrame frame;
    private final JTextField nicknameField = UiTheme.field("");
    private final JTextField hostField = UiTheme.field("127.0.0.1");
    private final JTextField portField = UiTheme.field("5050");
    private final JLabel message = UiTheme.label(" ", UiTheme.SMALL, UiTheme.MUTED);
    private final RoundButton findButton = new RoundButton("TÌM SERVER TRONG MẠNG LAN", UiTheme.CARD2);

    public ConnectPanel(MainFrame frame) {
        this.frame = frame;
        setBackground(UiTheme.BG);
        setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setBackground(UiTheme.CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));
        card.setMaximumSize(new Dimension(500, 520));

        JLabel title = UiTheme.label("KẾT NỐI SERVER", UiTheme.HEADING, UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundButton connectButton = new RoundButton("KẾT NỐI", UiTheme.ACCENT);
        connectButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        connectButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        connectButton.addActionListener(e -> connect());

        findButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        findButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        findButton.addActionListener(e -> findServer());

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(UiTheme.label("Nhập nickname và địa chỉ IP của máy chủ", UiTheme.SMALL, UiTheme.MUTED));
        card.add(Box.createVerticalStrut(18));
        card.add(row("Nickname (2-16 ký tự)", nicknameField));
        card.add(Box.createVerticalStrut(12));
        card.add(row("Địa chỉ IP server", hostField));
        card.add(Box.createVerticalStrut(12));
        card.add(row("Cổng TCP", portField));
        card.add(Box.createVerticalStrut(20));
        card.add(connectButton);
        card.add(Box.createVerticalStrut(10));
        card.add(findButton);
        card.add(Box.createVerticalStrut(16));
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(message);

        add(card);
    }

    private JPanel row(String label, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        panel.add(UiTheme.label(label, UiTheme.SMALL, UiTheme.MUTED), BorderLayout.NORTH);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void connect() {
        String nickname = nicknameField.getText().trim();
        String host = hostField.getText().trim();
        int port = parsePort();
        if (nickname.length() < 2 || nickname.length() > 16) {
            setMessage("Nickname phải từ 2 đến 16 ký tự.", UiTheme.RED);
            return;
        }
        if (host.isEmpty()) {
            setMessage("Hãy nhập địa chỉ IP của server.", UiTheme.RED);
            return;
        }
        try {
            frame.client().connect(host, port, frame);
            frame.client().send(MessageType.LOGIN, Map.of("nickname", nickname));
            frame.beginSession(host);
            setMessage("Đang đăng nhập...", UiTheme.MUTED);
        } catch (Exception e) {
            setMessage("Không kết nối được tới " + host + ":" + port + " - " + e.getMessage(), UiTheme.RED);
        }
    }

    private void findServer() {
        findButton.setEnabled(false);
        setMessage("Đang tìm server trong mạng LAN...", UiTheme.MUTED);
        Thread thread = new Thread(() -> {
            String[] found = ServerFinder.find();
            SwingUtilities.invokeLater(() -> {
                findButton.setEnabled(true);
                if (found == null) {
                    setMessage("Không tìm thấy server. Hãy nhập IP thủ công.", UiTheme.RED);
                } else {
                    hostField.setText(found[0]);
                    portField.setText(found[1]);
                    setMessage("Tìm thấy server: " + found[0] + ":" + found[1], UiTheme.GREEN);
                }
            });
        }, "server-finder");
        thread.setDaemon(true);
        thread.start();
    }

    private int parsePort() {
        try {
            return Integer.parseInt(portField.getText().trim());
        } catch (Exception e) {
            portField.setText("5050");
            return 5050;
        }
    }

    private void setMessage(String text, Color color) {
        message.setText(text);
        message.setForeground(color);
    }
}
