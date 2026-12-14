package quizgame.common;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NetConfig {

    public static final int TCP_PORT = 5050;
    public static final int UDP_DISCOVERY_PORT = 5051;
    public static final String MULTICAST_GROUP = "230.0.0.1";
    public static final int MULTICAST_PORT = 5052;
    public static final int HTTP_PORT = 8080;
    public static final int RMI_PORT = 1099;
    public static final int RMI_OBJECT_PORT = 1100;
    public static final String RMI_NAME = "StatsService";

    public static final int MAX_PLAYERS = 5;
    public static final int MIN_PLAYERS = 2;
    public static final int QUESTIONS_PER_GAME = 10;
    public static final int SECONDS_PER_QUESTION = 15;
    public static final int POINTS_PER_CORRECT = 100;
    public static final long REVEAL_DELAY_MS = 3500;

    public static final boolean ENABLE_UDP = true;
    public static final boolean ENABLE_HTTP = true;
    public static final boolean ENABLE_MULTICAST = true;
    public static final boolean ENABLE_RMI = true;

    // Tài khoản quản trị web (HTTP Basic Auth). Có thể đổi khi chạy server:
    //   -Dquiz.admin.user=... -Dquiz.admin.password=...
    public static final String ADMIN_USER = System.getProperty("quiz.admin.user", "admin");
    public static final String ADMIN_PASSWORD = System.getProperty("quiz.admin.password", "admin123");

    private NetConfig() {
    }

    public static List<String> localIpv4() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback()) {
                    continue;
                }
                for (InetAddress address : Collections.list(nic.getInetAddresses())) {
                    if (address.getAddress().length == 4) {
                        result.add(address.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static String firstIpv4() {
        List<String> list = localIpv4();
        return list.isEmpty() ? "127.0.0.1" : list.get(0);
    }
}
