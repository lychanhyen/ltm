package quizgame.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import quizgame.client.GameClient;
import quizgame.client.MulticastListener;
import quizgame.client.ui.theme.UiTheme;
import quizgame.common.Message;
import quizgame.common.MessageType;
import quizgame.common.JsonCodec;
import quizgame.common.dto.GameResult;
import quizgame.common.dto.GameStart;
import quizgame.common.dto.Notice;
import quizgame.common.dto.QuestionResult;
import quizgame.common.dto.QuestionView;
import quizgame.common.dto.RoomState;

public class MainFrame extends JFrame implements GameClient.Listener {

    public static final String HOME = "home";
    public static final String CONNECT = "connect";
    public static final String LOBBY = "lobby";
    public static final String WAITING = "waiting";
    public static final String QUIZ = "quiz";
    public static final String RESULT = "result";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final GameClient client = new GameClient();
    private final JLabel statusLabel = new JLabel("Chưa kết nối");

    private final HomePanel homePanel;
    private final ConnectPanel connectPanel;
    private final LobbyPanel lobbyPanel;
    private final WaitingPanel waitingPanel;
    private final QuizPanel quizPanel;
    private final ResultPanel resultPanel;

    private String nickname = "";
    private String serverHost = "127.0.0.1";
    private String current = HOME;

    public MainFrame() {
        super("Quiz Arena - Game trắc nghiệm trực tuyến");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1060, 740);
        setMinimumSize(new Dimension(940, 660));
        setLocationRelativeTo(null);

        root.setBackground(UiTheme.BG);
        homePanel = new HomePanel(this);
        connectPanel = new ConnectPanel(this);
        lobbyPanel = new LobbyPanel(this);
        waitingPanel = new WaitingPanel(this);
        quizPanel = new QuizPanel(this);
        resultPanel = new ResultPanel(this);

        root.add(homePanel, HOME);
        root.add(connectPanel, CONNECT);
        root.add(lobbyPanel, LOBBY);
        root.add(waitingPanel, WAITING);
        root.add(quizPanel, QUIZ);
        root.add(resultPanel, RESULT);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.BG);
        content.add(root, BorderLayout.CENTER);
        content.add(statusBar(), BorderLayout.SOUTH);
        setContentPane(content);

        show(HOME);
    }

    private JPanel statusBar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BG2);
        panel.setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));
        statusLabel.setFont(UiTheme.SMALL);
        statusLabel.setForeground(UiTheme.MUTED);
        panel.add(statusLabel, BorderLayout.WEST);
        JLabel hint = UiTheme.label("TCP " + serverHost, UiTheme.SMALL, new Color(0x5B5B7A));
        panel.add(hint, BorderLayout.EAST);
        return panel;
    }

    public void show(String card) {
        cards.show(root, card);
        current = card;
    }

    public void status(String text) {
        status(text, UiTheme.MUTED);
    }

    public void status(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    public GameClient client() {
        return client;
    }

    public String nickname() {
        return nickname;
    }

    public String serverHost() {
        return serverHost;
    }

    public void beginSession(String host) {
        serverHost = host;
        MulticastListener listener = new MulticastListener(text -> status("Multicast: " + text, UiTheme.CYAN));
        Thread thread = new Thread(listener, "multicast");
        thread.setDaemon(true);
        thread.start();
    }

    public void leaveRoom() {
        client.send(MessageType.LEAVE_ROOM, null);
        status("Đã rời phòng", UiTheme.MUTED);
        show(LOBBY);
    }

    @Override
    public void onMessage(Message message) {
        SwingUtilities.invokeLater(() -> handle(message));
    }

    private void handle(Message message) {
        switch (message.type) {
            case MessageType.LOGIN_OK -> {
                nickname = JsonCodec.payload(message, String.class);
                lobbyPanel.setNickname(nickname);
                status("Xin chào " + nickname + "! Chọn tạo phòng hoặc nhập mã phòng.", UiTheme.GREEN);
                show(LOBBY);
            }
            case MessageType.ROOM_UPDATED -> {
                RoomState room = JsonCodec.payload(message, RoomState.class);
                waitingPanel.update(room, nickname);
                if ("WAITING".equals(room.state)) {
                    show(WAITING);
                }
            }
            case MessageType.GAME_STARTING -> {
                GameStart start = JsonCodec.payload(message, GameStart.class);
                quizPanel.start(start.total, start.seconds);
                show(QUIZ);
            }
            case MessageType.QUESTION -> quizPanel.showQuestion(JsonCodec.payload(message, QuestionView.class));
            case MessageType.ANSWER_ACCEPTED -> quizPanel.markAnswered(JsonCodec.payload(message, String.class));
            case MessageType.QUESTION_RESULT ->
                    quizPanel.showResult(JsonCodec.payload(message, QuestionResult.class));
            case MessageType.GAME_OVER -> {
                resultPanel.show(JsonCodec.payload(message, GameResult.class), nickname);
                show(RESULT);
            }
            case MessageType.NOTICE -> status(JsonCodec.payload(message, Notice.class).message, UiTheme.MUTED);
            case MessageType.ERROR -> status(JsonCodec.payload(message, Notice.class).message, UiTheme.RED);
            default -> {
            }
        }
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            if (!client.isConnected()) {
                return;
            }
            client.close();
            status(reason, UiTheme.RED);
            if (!CONNECT.equals(current)) {
                JOptionPane.showMessageDialog(this, reason, "Mất kết nối", JOptionPane.WARNING_MESSAGE);
                show(CONNECT);
            }
        });
    }
}
