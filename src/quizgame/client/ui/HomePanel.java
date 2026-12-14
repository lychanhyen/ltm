package quizgame.client.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import quizgame.client.ui.theme.RoundButton;
import quizgame.client.ui.theme.UiTheme;

public class HomePanel extends JPanel {

    public HomePanel(MainFrame frame) {
        setBackground(UiTheme.BG);
        setLayout(new GridBagLayout());

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel tag = UiTheme.label("LẬP TRÌNH MẠNG  •  CLIENT - SERVER  •  JAVA SOCKET", UiTheme.SMALL, UiTheme.CYAN);
        tag.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = UiTheme.label("QUIZ ARENA", UiTheme.TITLE, UiTheme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = UiTheme.label("Game trắc nghiệm kiến thức trực tuyến", UiTheme.BODY, UiTheme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        RoundButton play = button("BẮT ĐẦU CHƠI", UiTheme.ACCENT);
        play.addActionListener(e -> frame.show(MainFrame.CONNECT));

        RoundButton stats = button("BẢNG XẾP HẠNG TỔNG (RMI)", UiTheme.CARD2);
        stats.addActionListener(e -> new StatsDialog(frame).setVisible(true));

        RoundButton help = button("HƯỚNG DẪN", UiTheme.CARD2);
        help.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "1. Nhập nickname và kết nối tới server (127.0.0.1 nếu chạy cùng máy).\n"
                        + "2. Tạo phòng mới hoặc nhập mã phòng để tham gia.\n"
                        + "3. Chủ phòng bấm BẮT ĐẦU khi có ít nhất 2 người.\n"
                        + "4. Mỗi câu có 15 giây, trả lời đúng được 100 điểm.\n"
                        + "5. Trả lời xong không đổi được đáp án.",
                "Hướng dẫn", JOptionPane.INFORMATION_MESSAGE));

        box.add(tag);
        box.add(Box.createVerticalStrut(12));
        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(subtitle);
        box.add(Box.createVerticalStrut(34));
        box.add(play);
        box.add(Box.createVerticalStrut(12));
        box.add(stats);
        box.add(Box.createVerticalStrut(12));
        box.add(help);

        add(box);
    }

    private RoundButton button(String text, java.awt.Color color) {
        RoundButton button = new RoundButton(text, color);
        button.setMaximumSize(new Dimension(320, 48));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        return button;
    }
}
