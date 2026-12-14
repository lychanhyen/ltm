package quizgame.server.game;

import quizgame.server.net.ClientHandler;

public class Player {

    public final int id;
    public final String nickname;
    public final ClientHandler handler;

    public int score;
    public boolean answered;
    public String chosen;
    public int lastDelta;

    public Player(int id, String nickname, ClientHandler handler) {
        this.id = id;
        this.nickname = nickname;
        this.handler = handler;
    }

    public void send(String type, Object payload) {
        handler.send(type, payload);
    }
}
