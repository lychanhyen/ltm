package quizgame.server;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import quizgame.server.ui.ServerFrame;

public class ServerMain {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        ServerContext ctx = new ServerContext();
        SwingUtilities.invokeLater(() -> {
            ServerFrame frame = new ServerFrame(ctx);
            ctx.setLogger(frame::log);
            frame.setVisible(true);
            Thread thread = new Thread(ctx::start, "server-bootstrap");
            thread.setDaemon(true);
            thread.start();
        });
    }
}
