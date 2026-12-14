package quizgame.client;

import java.io.BufferedReader;
import java.io.IOException;

import quizgame.common.JsonCodec;

public class ServerListener implements Runnable {

    private final BufferedReader in;
    private final GameClient.Listener listener;

    public ServerListener(BufferedReader in, GameClient.Listener listener) {
        this.in = in;
        this.listener = listener;
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (!line.isBlank()) {
                    try {
                        listener.onMessage(JsonCodec.decode(line.trim()));
                    } catch (Exception ignored) {
                    }
                }
            }
            listener.onDisconnected("Server đã đóng kết nối");
        } catch (IOException e) {
            listener.onDisconnected("Mất kết nối tới server");
        }
    }
}
