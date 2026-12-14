package quizgame.client;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

import quizgame.common.NetConfig;

public final class ServerFinder {

    private ServerFinder() {
    }

    public static String[] find() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(1500);
            socket.setBroadcast(true);
            byte[] request = "QUIZ_DISCOVER".getBytes(StandardCharsets.UTF_8);

            socket.send(new DatagramPacket(request, request.length,
                    InetAddress.getByName("255.255.255.255"), NetConfig.UDP_DISCOVERY_PORT));
            socket.send(new DatagramPacket(request, request.length,
                    InetAddress.getLoopbackAddress(), NetConfig.UDP_DISCOVERY_PORT));

            byte[] buffer = new byte[256];
            DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
            socket.receive(reply);

            String text = new String(reply.getData(), 0, reply.getLength(), StandardCharsets.UTF_8);
            String[] parts = text.split("\\|");
            if (parts.length >= 4 && "QUIZ_SERVER".equals(parts[0])) {
                return new String[] { parts[2], parts[3] };
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }
}
