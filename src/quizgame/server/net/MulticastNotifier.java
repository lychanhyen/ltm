package quizgame.server.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;

import quizgame.common.NetConfig;
import quizgame.server.ServerContext;

public class MulticastNotifier {

    private final ServerContext ctx;
    private MulticastSocket socket;

    public MulticastNotifier(ServerContext ctx) {
        this.ctx = ctx;
    }

    public void start() throws IOException {
        socket = new MulticastSocket();
        socket.setTimeToLive(1);
    }

    public void send(String text) {
        if (socket == null) {
            return;
        }
        try {
            byte[] data = ("QUIZ_NOTICE|" + text).getBytes(StandardCharsets.UTF_8);
            DatagramPacket packet = new DatagramPacket(data, data.length,
                    InetAddress.getByName(NetConfig.MULTICAST_GROUP), NetConfig.MULTICAST_PORT);
            socket.send(packet);
            ctx.log("Multicast: " + text);
        } catch (IOException e) {
            ctx.log("Multicast lỗi: " + e.getMessage());
        }
    }
}
