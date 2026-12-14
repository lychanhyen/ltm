package quizgame.client.ui.theme;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public final class UiTheme {

    public static final Color BG = new Color(0x12121F);
    public static final Color BG2 = new Color(0x1B1B2E);
    public static final Color CARD = new Color(0x24243A);
    public static final Color CARD2 = new Color(0x30304D);
    public static final Color ACCENT = new Color(0x7C5CFF);
    public static final Color ACCENT_HOVER = new Color(0x9478FF);
    public static final Color CYAN = new Color(0x22D3EE);
    public static final Color GREEN = new Color(0x22C55E);
    public static final Color RED = new Color(0xEF4444);
    public static final Color YELLOW = new Color(0xFACC15);
    public static final Color TEXT = new Color(0xF1F5F9);
    public static final Color MUTED = new Color(0x94A3B8);

    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 15);
    public static final Font BOLD = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font HEADING = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 44);
    public static final Font QUESTION = new Font("Segoe UI", Font.BOLD, 21);

    private UiTheme() {
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static JTextField field(String text) {
        JTextField field = new JTextField(text);
        field.setFont(BODY);
        field.setBackground(BG);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3A3A5C), 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        return field;
    }

    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        return panel;
    }

    public static JPanel transparent() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        return panel;
    }
}
