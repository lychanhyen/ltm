package quizgame.client;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import quizgame.client.ui.MainFrame;

public class ClientMain {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
