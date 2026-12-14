package quizgame.server.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import quizgame.server.ServerContext;
import quizgame.server.dao.PlayerDao;
import quizgame.server.game.Player;
import quizgame.server.net.ClientHandler;

public class PlayerService {

    private final ServerContext ctx;
    private final PlayerDao playerDao = new PlayerDao();
    private final Map<String, Player> online = new ConcurrentHashMap<>();

    public PlayerService(ServerContext ctx) {
        this.ctx = ctx;
    }

    public Player login(String nickname, ClientHandler handler) {
        String name = nickname.trim().replaceAll("\\s+", " ");
        if (!name.matches("[\\p{L}0-9 _]{2,16}")) {
            throw new IllegalArgumentException("Nickname phải 2-16 ký tự, chỉ gồm chữ, số, khoảng trắng");
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (online.containsKey(key)) {
            throw new IllegalArgumentException("Nickname \"" + name + "\" đang được sử dụng");
        }
        int id = 0;
        try {
            id = playerDao.upsert(name);
        } catch (Exception e) {
            ctx.log("DB: không lưu được người chơi - " + e.getMessage());
        }
        Player player = new Player(id, name, handler);
        if (online.putIfAbsent(key, player) != null) {
            throw new IllegalArgumentException("Nickname \"" + name + "\" đang được sử dụng");
        }
        return player;
    }

    public void logout(Player player) {
        if (player == null) {
            return;
        }
        online.remove(player.nickname.toLowerCase(Locale.ROOT));
        ctx.roomService().onDisconnect(player);
        ctx.log("Rời hệ thống: " + player.nickname);
    }

    public int onlineCount() {
        return online.size();
    }

    public Collection<Player> onlinePlayers() {
        return new ArrayList<>(online.values());
    }
}
