package quizgame.server;

import java.time.LocalTime;
import java.util.function.Consumer;

import quizgame.common.NetConfig;
import quizgame.server.dao.Database;
import quizgame.server.dao.GameDao;
import quizgame.server.net.MulticastNotifier;
import quizgame.server.net.TcpServer;
import quizgame.server.net.UdpDiscoveryService;
import quizgame.server.service.PlayerService;
import quizgame.server.service.QuestionService;
import quizgame.server.service.RoomService;
import quizgame.server.service.StatsServiceImpl;
import quizgame.server.web.HttpAdminServer;

public class ServerContext {

    private Consumer<String> logger = System.out::println;

    private final GameDao gameDao = new GameDao();
    private final QuestionService questionService = new QuestionService(this);
    private final PlayerService playerService = new PlayerService(this);
    private final RoomService roomService = new RoomService(this);

    private TcpServer tcpServer;
    private MulticastNotifier multicastNotifier;
    private HttpAdminServer httpAdminServer;

    public void setLogger(Consumer<String> logger) {
        this.logger = logger;
    }

    public void log(String text) {
        logger.accept(LocalTime.now().withNano(0) + "  " + text);
    }

    public void start() {
        try {
            Database.check();
            log("Kết nối MySQL: OK (database quiz_game)");
        } catch (Exception e) {
            log("CẢNH BÁO: chưa kết nối được MySQL - " + e.getMessage());
            log("Hãy import sql/quiz_game.sql và kiểm tra root/password trong Database.java");
        }

        tcpServer = new TcpServer(this);
        try {
            tcpServer.start();
            log("TCP server lắng nghe ở cổng " + NetConfig.TCP_PORT);
        } catch (Exception e) {
            log("KHÔNG mở được cổng TCP " + NetConfig.TCP_PORT + ": " + e.getMessage());
        }

        if (NetConfig.ENABLE_UDP) {
            try {
                UdpDiscoveryService udp = new UdpDiscoveryService(this);
                udp.start();
                Thread thread = new Thread(udp, "udp-discovery");
                thread.setDaemon(true);
                thread.start();
                log("UDP discovery ở cổng " + NetConfig.UDP_DISCOVERY_PORT);
            } catch (Exception e) {
                log("UDP lỗi (không ảnh hưởng game): " + e.getMessage());
            }
        }

        if (NetConfig.ENABLE_MULTICAST) {
            try {
                multicastNotifier = new MulticastNotifier(this);
                multicastNotifier.start();
                log("Multicast " + NetConfig.MULTICAST_GROUP + ":" + NetConfig.MULTICAST_PORT);
            } catch (Exception e) {
                log("Multicast lỗi (không ảnh hưởng game): " + e.getMessage());
            }
        }

        if (NetConfig.ENABLE_HTTP) {
            try {
                httpAdminServer = new HttpAdminServer(this);
                httpAdminServer.start();
                log("Web quản trị: http://localhost:" + NetConfig.HTTP_PORT);
            } catch (Exception e) {
                log("HTTP lỗi (không ảnh hưởng game): " + e.getMessage());
            }
        }

        if (NetConfig.ENABLE_RMI) {
            try {
                StatsServiceImpl.start(this);
                log("RMI " + NetConfig.RMI_NAME + " ở cổng " + NetConfig.RMI_PORT);
            } catch (Exception e) {
                log("RMI lỗi (không ảnh hưởng game): " + e.getMessage());
            }
        }
    }

    public void announce(String text) {
        if (multicastNotifier != null) {
            multicastNotifier.send(text);
        }
    }

    public GameDao gameDao() {
        return gameDao;
    }

    public QuestionService questionService() {
        return questionService;
    }

    public PlayerService playerService() {
        return playerService;
    }

    public RoomService roomService() {
        return roomService;
    }

    public TcpServer tcpServer() {
        return tcpServer;
    }

    public HttpAdminServer httpAdminServer() {
        return httpAdminServer;
    }
}
