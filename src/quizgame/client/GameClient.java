package quizgame.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import quizgame.common.JsonCodec;
import quizgame.common.Message;

public class GameClient {

    public interface Listener {

        void onMessage(Message message);

        void onDisconnected(String reason);
    }

    private Socket socket;
    private PrintWriter out;
    private volatile boolean connected;

    public void connect(String host, int port, Listener listener) throws IOException {
        close();
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        socket.setTcpNoDelay(true);
        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        connected = true;
        Thread thread = new Thread(new ServerListener(in, listener), "server-listener");
        thread.setDaemon(true);
        thread.start();
    }

    public synchronized void send(String type, Object payload) {
        if (out == null || !connected) {
            return;
        }
        out.println(JsonCodec.encode(type, payload));
        out.flush();
    }

    public boolean isConnected() {
        return connected;
    }

    public void close() {
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        socket = null;
        out = null;
    }
}
