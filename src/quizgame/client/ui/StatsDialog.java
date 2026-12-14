package quizgame.client.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.rmi.registry.LocateRegistry;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.NetConfig;
import quizgame.common.dto.PlayerStat;
import quizgame.rmi.StatsService;

public class StatsDialog extends JDialog {

    private final MainFrame frame;
    private final JLabel totalLabel = UiTheme.label("-", new Font("Segoe UI", Font.BOLD, 28), UiTheme.CYAN);
    private final JLabel bestLabel = UiTheme.label("-", new Font("Segoe UI", Font.BOLD, 28), UiTheme.YELLOW);
    private final JPanel topBox = new JPanel();
    private final JLabel message = UiTheme.label(" ", UiTheme.SMALL, UiTheme.MUTED);

    public StatsDialog(MainFrame frame) {
        super(frame, "Bảng xếp hạng tổng - Java RMI", true);
        this.frame = frame;
        setSize(560, 580);
        setLocationRelativeTo(frame);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(UiTheme.BG);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        setContentPane(content);

        JPanel head = new JPanel();
        head.setBackground(UiTheme.BG);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.label("BẢNG XẾP HẠNG TỔNG", UiTheme.HEADING, UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(6));
        head.add(message);
        head.add(Box.createVerticalStrut(16));

        JPanel cards = new JPanel(new GridLayout(1, 2, 12, 0));
        cards.setBackground(UiTheme.BG);
        cards.add(statCard("Trận đã chơi", totalLabel));
        cards.add(statCard("Điểm cao nhất", bestLabel));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        head.add(cards);

        content.add(head, BorderLayout.NORTH);

        topBox.setBackground(UiTheme.CARD);
        topBox.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        topBox.setLayout(new BoxLayout(topBox, BoxLayout.Y_AXIS));
        content.add(topBox, BorderLayout.CENTER);

        RoundButton refresh = new RoundButton("TẢI LẠI", UiTheme.ACCENT);
        refresh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        refresh.addActionListener(e -> load());
        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(UiTheme.BG);
        south.add(refresh, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);

        load();
    }

    private JPanel statCard(String key, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        panel.add(UiTheme.label(key, UiTheme.SMALL, UiTheme.MUTED), BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    @SuppressWarnings("unchecked")
    private void load() {
        message.setText("Đang gọi RMI tới " + frame.serverHost() + ":" + NetConfig.RMI_PORT + "...");
        message.setForeground(UiTheme.MUTED);
        totalLabel.setText("-");
        bestLabel.setText("-");
        topBox.removeAll();
        topBox.revalidate();

        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                StatsService service = (StatsService) LocateRegistry
                        .getRegistry(frame.serverHost(), NetConfig.RMI_PORT)
                        .lookup(NetConfig.RMI_NAME);
                return new Object[] { service.totalGames(), service.bestScore(), service.topPlayers(10) };
            }

            @Override
            protected void done() {
                try {
                    Object[] data = get();
                    totalLabel.setText(String.valueOf(data[0]));
                    bestLabel.setText(String.valueOf(data[1]));
                    List<PlayerStat> top = (List<PlayerStat>) data[2];
                    topBox.removeAll();
                    if (top.isEmpty()) {
                        topBox.add(UiTheme.label("Chưa có dữ liệu trận đấu", UiTheme.SMALL, UiTheme.MUTED));
                    }
                    for (int i = 0; i < top.size(); i++) {
                        PlayerStat stat = top.get(i);
                        JLabel row = UiTheme.label((i + 1) + ".   " + stat.nickname + "   —   "
                                + stat.totalScore + " điểm (" + stat.games + " trận)", UiTheme.BODY,
                                i == 0 ? UiTheme.CYAN : UiTheme.TEXT);
                        row.setAlignmentX(Component.LEFT_ALIGNMENT);
                        topBox.add(row);
                        topBox.add(Box.createVerticalStrut(6));
                    }
                    topBox.revalidate();
                    topBox.repaint();
                    message.setText("Dữ liệu lấy từ server qua Java RMI");
                    message.setForeground(UiTheme.GREEN);
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    message.setText("Không lấy được thống kê: " + cause.getMessage());
                    message.setForeground(UiTheme.RED);
                }
            }
        }.execute();
    }
}
