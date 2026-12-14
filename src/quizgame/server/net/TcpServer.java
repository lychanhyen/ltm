package quizgame.server.net;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import quizgame.common.NetConfig;
import quizgame.server.ServerContext;

public class TcpServer {

    private final ServerContext ctx;
    private ServerSocket serverSocket;
    private volatile boolean running;
    private int counter;

    public TcpServer(ServerContext ctx) {
        this.ctx = ctx;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(NetConfig.TCP_PORT);
        running = true;
        Thread thread = new Thread(this::acceptLoop, "tcp-accept");
        thread.setDaemon(true);
        thread.start();
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                counter++;
                ClientHandler handler = new ClientHandler(socket, ctx);
                Thread thread = new Thread(handler, "client-" + counter);
                thread.setDaemon(true);
                thread.start();
                ctx.log("Kết nối #" + counter + " từ " + socket.getRemoteSocketAddress());
            } catch (IOException e) {
                if (running) {
                    ctx.log("Lỗi accept: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
    }
}
