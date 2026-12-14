package quizgame.server.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.net.URI;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import quizgame.common.NetConfig;
import quizgame.server.ServerContext;

public class ServerFrame extends JFrame {

    private static final Color BG = new Color(0x12121F);
    private static final Color CARD = new Color(0x24243A);
    private static final Color TEXT = new Color(0xE8E9F3);
    private static final Color MUTED = new Color(0x94A3B8);
    private static final Color CYAN = new Color(0x22D3EE);

    private final ServerContext ctx;
    private final JTextArea logArea = new JTextArea();
    private final JLabel onlineLabel = new JLabel("0");
    private final JLabel roomLabel = new JLabel("0");

    public ServerFrame(ServerContext ctx) {
        super("Quiz Arena - Máy chủ");
        this.ctx = ctx;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(new Dimension(940, 620));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(header(), BorderLayout.NORTH);
        add(logPanel(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);

        javax.swing.Timer timer = new javax.swing.Timer(2000, e -> refresh());
        timer.start();
    }

    public void log(String text) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));

        JLabel title = new JLabel("QUIZ ARENA  •  SERVER");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(CYAN);
        panel.add(title, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(1, 4, 12, 0));
        info.setBackground(BG);
        info.add(card("IP LAN", String.join(", ", NetConfig.localIpv4())));
        info.add(card("TCP", String.valueOf(NetConfig.TCP_PORT)));
        info.add(card("Online", "0"));
        info.add(card("Phòng", "0"));
        panel.add(info, BorderLayout.CENTER);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BG);
        wrap.add(panel, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel card(String key, String value) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel keyLabel = new JLabel(key);
        keyLabel.setForeground(MUTED);
        keyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(TEXT);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        if ("Online".equals(key)) {
            onlineLabel.setForeground(TEXT);
            onlineLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
            panel.add(keyLabel, BorderLayout.NORTH);
            panel.add(onlineLabel, BorderLayout.CENTER);
        } else if ("Phòng".equals(key)) {
            roomLabel.setForeground(TEXT);
            roomLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
            panel.add(keyLabel, BorderLayout.NORTH);
            panel.add(roomLabel, BorderLayout.CENTER);
        } else {
            panel.add(keyLabel, BorderLayout.NORTH);
            panel.add(valueLabel, BorderLayout.CENTER);
        }
        return panel;
    }

    private JScrollPane logPanel() {
        logArea.setEditable(false);
        logArea.setBackground(new Color(0x0B0B14));
        logArea.setForeground(new Color(0xB8F5C1));
        logArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 22));
        return scroll;
    }

    private JPanel footer() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 22, 16, 22));

        JButton web = button("Mở web quản trị  (localhost:" + NetConfig.HTTP_PORT + ")");
        web.addActionListener(this::openWeb);
        JButton exit = button("Thoát server");
        exit.addActionListener(e -> System.exit(0));

        JPanel right = new JPanel(new GridLayout(1, 2, 10, 0));
        right.setBackground(BG);
        right.add(web);
        right.add(exit);
        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    private JButton button(String text) {
        JButton button = new JButton(text);
        button.setBackground(CARD);
        button.setForeground(TEXT);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return button;
    }

    private void openWeb(ActionEvent event) {
        try {
            Desktop.getDesktop().browse(new URI("http://localhost:" + NetConfig.HTTP_PORT));
        } catch (Exception e) {
            log("Không mở được trình duyệt: " + e.getMessage());
        }
    }

    private void refresh() {
        onlineLabel.setText(String.valueOf(ctx.playerService().onlineCount()));
        roomLabel.setText(String.valueOf(ctx.roomService().roomCount()));
    }
}
