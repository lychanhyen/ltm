import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.util.Base64;
import java.util.Map;

import quizgame.client.ServerFinder;
import quizgame.common.JsonCodec;
import quizgame.common.Message;
import quizgame.common.MessageType;
import quizgame.common.NetConfig;
import quizgame.common.dto.GameResult;
import quizgame.common.dto.Notice;
import quizgame.common.dto.QuestionResult;
import quizgame.common.dto.QuestionView;
import quizgame.common.dto.RoomState;
import quizgame.rmi.StatsService;
import quizgame.server.ServerContext;

public class TestGame {

    static class Client {
        final String nickname;
        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;
        volatile String roomCode;
        volatile boolean over;
        volatile int questions;

        Client(String nickname) throws Exception {
            this.nickname = nickname;
            socket = new Socket("127.0.0.1", NetConfig.TCP_PORT);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            send(MessageType.LOGIN, Map.of("nickname", nickname));
            Thread t = new Thread(this::loop, "c-" + nickname);
            t.setDaemon(true);
            t.start();
        }

        void send(String type, Object payload) {
            out.println(JsonCodec.encode(type, payload));
            out.flush();
        }

        void loop() {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    Message m = JsonCodec.decode(line);
                    switch (m.type) {
                        case MessageType.LOGIN_OK -> System.out.println("  " + nickname + " LOGIN_OK");
                        case MessageType.ROOM_UPDATED -> {
                            RoomState rs = JsonCodec.payload(m, RoomState.class);
                            roomCode = rs.code;
                            System.out.println("  " + nickname + " ROOM " + rs.code + " state=" + rs.state
                                    + " players=" + rs.players.size() + " host=" + rs.host);
                        }
                        case MessageType.GAME_STARTING -> System.out.println("  " + nickname + " GAME_STARTING");
                        case MessageType.QUESTION -> {
                            QuestionView q = JsonCodec.payload(m, QuestionView.class);
                            questions++;
                            System.out.println("  " + nickname + " Q" + q.index + "/" + q.total + " -> " + q.content);
                            send(MessageType.ANSWER, Map.of("index", q.index, "option", "B"));
                        }
                        case MessageType.ANSWER_ACCEPTED ->
                                System.out.println("  " + nickname + " accepted " + JsonCodec.payload(m, String.class));
                        case MessageType.QUESTION_RESULT -> {
                            QuestionResult r = JsonCodec.payload(m, QuestionResult.class);
                            System.out.println("  " + nickname + " result correct=" + r.correctOption
                                    + " allAnswered=" + r.allAnswered);
                        }
                        case MessageType.GAME_OVER -> {
                            GameResult g = JsonCodec.payload(m, GameResult.class);
                            System.out.println("  " + nickname + " GAME_OVER winner=" + g.ranking.get(0).nickname
                                    + " score=" + g.ranking.get(0).score);
                            over = true;
                        }
                        case MessageType.NOTICE -> System.out.println("  " + nickname + " NOTICE "
                                + JsonCodec.payload(m, Notice.class).message);
                        case MessageType.ERROR -> System.out.println("  " + nickname + " ERROR "
                                + JsonCodec.payload(m, Notice.class).message);
                        default -> {
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("  " + nickname + " listener ended: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ServerContext ctx = new ServerContext();
        ctx.start();
        Thread.sleep(1200);

        System.out.println("[1] UDP discovery");
        String[] found = ServerFinder.find();
        System.out.println("    found=" + (found == null ? "null" : found[0] + ":" + found[1]));

        System.out.println("[2] HTTP admin");
        HttpURLConnection http = (HttpURLConnection) new URL("http://127.0.0.1:8080/").openConnection();
        http.setConnectTimeout(3000);
        String credentials = Base64.getEncoder().encodeToString(
                (NetConfig.ADMIN_USER + ":" + NetConfig.ADMIN_PASSWORD).getBytes(StandardCharsets.UTF_8));
        http.setRequestProperty("Authorization", "Basic " + credentials);
        int code = http.getResponseCode();
        int length = http.getInputStream().readAllBytes().length;
        System.out.println("    status=" + code + " bytes=" + length);

        System.out.println("[3] Game flow");
        Client an = new Client("An");
        Client binh = new Client("Binh");
        Thread.sleep(600);
        an.send(MessageType.CREATE_ROOM, null);
        Thread.sleep(800);
        System.out.println("    room code = " + an.roomCode);
        if (an.roomCode == null) {
            System.out.println("FAIL: khong tao duoc phong");
            System.exit(1);
        }
        binh.send(MessageType.JOIN_ROOM, Map.of("code", an.roomCode));
        Thread.sleep(800);
        an.send(MessageType.START_GAME, null);

        long deadline = System.currentTimeMillis() + 100_000;
        while (!an.over && System.currentTimeMillis() < deadline) {
            Thread.sleep(300);
        }
        System.out.println("    finished=" + an.over + " questions=" + an.questions);

        System.out.println("[4] RMI stats");
        try {
            StatsService stats = (StatsService) LocateRegistry
                    .getRegistry("127.0.0.1", NetConfig.RMI_PORT).lookup(NetConfig.RMI_NAME);
            System.out.println("    totalGames=" + stats.totalGames() + " bestScore=" + stats.bestScore()
                    + " top=" + stats.topPlayers(5).size());
        } catch (Exception e) {
            System.out.println("    RMI loi: " + e.getMessage());
        }

        System.out.println("[5] play again");
        an.send(MessageType.PLAY_AGAIN, null);
        Thread.sleep(700);
        System.out.println("    room state after play again = " + an.roomCode);
        Thread.sleep(400);

        System.out.println("DONE");
        System.exit(0);
    }
}
