package quizgame.server.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

import quizgame.common.NetConfig;
import quizgame.server.ServerContext;

public class UdpDiscoveryService implements Runnable {

    private final ServerContext ctx;
    private DatagramSocket socket;
    private volatile boolean running = true;

    public UdpDiscoveryService(ServerContext ctx) {
        this.ctx = ctx;
    }

    public void start() throws SocketException {
        socket = new DatagramSocket(NetConfig.UDP_DISCOVERY_PORT);
    }

    @Override
    public void run() {
        byte[] buffer = new byte[256];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String text = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                if (!text.startsWith("QUIZ_DISCOVER")) {
                    continue;
                }
                String reply = "QUIZ_SERVER|Quiz Arena|" + NetConfig.firstIpv4() + "|"
                        + NetConfig.TCP_PORT + "|" + NetConfig.HTTP_PORT;
                byte[] data = reply.getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(data, data.length, packet.getAddress(), packet.getPort()));
                ctx.log("UDP: trả lời tìm server cho " + packet.getAddress().getHostAddress());
            } catch (IOException e) {
                if (running) {
                    ctx.log("UDP lỗi: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        if (socket != null) {
            socket.close();
        }
    }
}
