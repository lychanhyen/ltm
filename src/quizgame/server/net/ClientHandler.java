package quizgame.server.net;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import quizgame.common.JsonCodec;
import quizgame.common.Message;
import quizgame.common.MessageType;
import quizgame.common.dto.Notice;
import quizgame.server.ServerContext;
import quizgame.server.game.Player;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerContext ctx;
    private final BufferedReader in;
    private final PrintWriter out;
    private Player player;
    private boolean closed;

    public ClientHandler(Socket socket, ServerContext ctx) throws IOException {
        this.socket = socket;
        this.ctx = ctx;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (!line.isBlank()) {
                    handle(line.trim());
                }
            }
        } catch (IOException e) {
            if (!closed) {
                ctx.log("Mất kết nối: " + (player == null ? socket.getRemoteSocketAddress() : player.nickname));
            }
        } finally {
            close();
        }
    }

    public void send(String type, Object payload) {
        synchronized (out) {
            out.println(JsonCodec.encode(type, payload));
            out.flush();
        }
    }

    private void handle(String line) {
        Message message;
        try {
            message = JsonCodec.decode(line);
        } catch (Exception e) {
            sendError("Dữ liệu không hợp lệ");
            return;
        }
        try {
            if (player == null && !MessageType.LOGIN.equals(message.type)) {
                sendError("Bạn phải đăng nhập trước");
                close();
                return;
            }
            switch (message.type) {
                case MessageType.LOGIN -> login(message);
                case MessageType.CREATE_ROOM -> ctx.roomService().create(player);
                case MessageType.JOIN_ROOM -> join(message);
                case MessageType.LEAVE_ROOM -> ctx.roomService().leave(player);
                case MessageType.START_GAME -> ctx.roomService().start(player);
                case MessageType.ANSWER -> answer(message);
                case MessageType.PLAY_AGAIN -> ctx.roomService().playAgain(player);
                case MessageType.PING -> send(MessageType.PONG, null);
                default -> sendError("Lệnh không hỗ trợ: " + message.type);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            sendError(e.getMessage());
        } catch (Exception e) {
            ctx.log("Lỗi khi xử lý " + message.type + ": " + e.getMessage());
            sendError("Server gặp lỗi khi xử lý yêu cầu");
        }
    }

    private void login(Message message) {
        if (player != null) {
            sendError("Bạn đã đăng nhập với nickname \"" + player.nickname + "\"");
            return;
        }
        String nickname = json(message).get("nickname").getAsString();
        player = ctx.playerService().login(nickname, this);
        send(MessageType.LOGIN_OK, player.nickname);
        ctx.log("Đăng nhập: " + player.nickname);
    }

    private void join(Message message) {
        String code = json(message).get("code").getAsString();
        ctx.roomService().join(code, player);
    }

    private void answer(Message message) {
        JsonObject data = json(message);
        int index = data.get("index").getAsInt();
        String option = data.get("option").getAsString().trim().toUpperCase();
        ctx.roomService().answer(player, index, option);
    }

    private void sendError(String text) {
        send(MessageType.ERROR, new Notice(text));
    }

    private static JsonObject json(Message message) {
        return JsonParser.parseString(message.data).getAsJsonObject();
    }

    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
        ctx.playerService().logout(player);
    }
}
