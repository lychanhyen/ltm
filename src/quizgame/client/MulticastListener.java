package quizgame.client;

import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import quizgame.common.NetConfig;

public class MulticastListener implements Runnable {

    private final Consumer<String> onNotice;

    public MulticastListener(Consumer<String> onNotice) {
        this.onNotice = onNotice;
    }

    @Override
    public void run() {
        MulticastSocket socket = null;
        try {
            socket = new MulticastSocket(NetConfig.MULTICAST_PORT);
            socket.joinGroup(InetAddress.getByName(NetConfig.MULTICAST_GROUP));
            byte[] buffer = new byte[512];
            while (!Thread.currentThread().isInterrupted()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String text = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                onNotice.accept(text);
            }
        } catch (Exception e) {
            onNotice.accept("Không nhận được multicast trên mạng này (" + e.getMessage() + ")");
        } finally {
            if (socket != null) {
                socket.close();
            }
        }
    }
}
