package quizgame.server.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import quizgame.common.MessageType;
import quizgame.common.NetConfig;
import quizgame.common.dto.Notice;
import quizgame.server.ServerContext;
import quizgame.server.game.GameSession;
import quizgame.server.game.Player;
import quizgame.server.game.Room;

public class RoomService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final ServerContext ctx;
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public RoomService(ServerContext ctx) {
        this.ctx = ctx;
    }

    public Room create(Player player) {
        leave(player);
        String code = newCode();
        Room room = new Room(code);
        room.add(player);
        rooms.put(code, room);
        ctx.log("Phòng " + code + " được tạo bởi " + player.nickname);
        broadcastRoom(room);
        return room;
    }

    public Room join(String code, Player player) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        Room target = rooms.get(normalized);
        if (target == null) {
            throw new IllegalArgumentException("Mã phòng không tồn tại");
        }
        Room current = findByPlayer(player);
        if (current == target) {
            throw new IllegalStateException("Bạn đã ở trong phòng này");
        }
        if (current != null && current.getState() == Room.State.PLAYING) {
            throw new IllegalStateException("Không thể đổi phòng khi trận đấu đang diễn ra");
        }
        if (target.getState() != Room.State.WAITING) {
            throw new IllegalStateException("Phòng đã bắt đầu chơi");
        }
        if (!target.addIfSpace(player, NetConfig.MAX_PLAYERS)) {
            throw new IllegalStateException("Phòng đã đủ " + NetConfig.MAX_PLAYERS + " người");
        }
        if (current != null) {
            detach(current, player);
        }
        ctx.log(player.nickname + " vào phòng " + target.getCode());
        broadcastRoom(target);
        return target;
    }

    public void leave(Player player) {
        Room room = findByPlayer(player);
        if (room != null) {
            detach(room, player);
        }
    }

    private void detach(Room room, Player player) {
        room.remove(player);
        if (room.isEmpty()) {
            close(room);
        } else {
            broadcastRoom(room);
        }
    }

    public void onDisconnect(Player player) {
        Room room = findByPlayer(player);
        leave(player);
        if (room != null && !room.isEmpty()) {
            room.broadcast(MessageType.NOTICE, new Notice(player.nickname + " đã rời phòng"));
        }
    }

    public void start(Player player) {
        Room room = require(player);
        if (!room.isHost(player)) {
            throw new IllegalStateException("Chỉ chủ phòng được bắt đầu");
        }
        if (room.getState() != Room.State.WAITING) {
            throw new IllegalStateException("Trận đấu đã bắt đầu");
        }
        if (room.size() < NetConfig.MIN_PLAYERS) {
            throw new IllegalStateException("Cần ít nhất " + NetConfig.MIN_PLAYERS + " người chơi");
        }
        GameSession session = new GameSession(room, ctx);
        room.setSession(session);
        ctx.log("Bắt đầu trận đấu ở phòng " + room.getCode());
        ctx.announce("GAME_START|" + room.getCode());
        session.start();
    }

    public void answer(Player player, int index, String option) {
        Room room = require(player);
        GameSession session = room.getSession();
        if (session == null) {
            throw new IllegalStateException("Trận đấu chưa bắt đầu");
        }
        session.submit(player, index, option);
    }

    public void playAgain(Player player) {
        Room room = require(player);
        if (!room.isHost(player)) {
            throw new IllegalStateException("Chỉ chủ phòng được chơi lại");
        }
        if (room.getState() != Room.State.FINISHED) {
            throw new IllegalStateException("Trận đấu chưa kết thúc");
        }
        GameSession session = room.getSession();
        if (session != null) {
            session.stop();
        }
        room.setSession(null);
        for (Player other : room.players()) {
            other.score = 0;
        }
        room.setState(Room.State.WAITING);
        broadcastRoom(room);
    }

    public Room findByPlayer(Player player) {
        for (Room room : rooms.values()) {
            if (room.contains(player)) {
                return room;
            }
        }
        return null;
    }

    public Collection<Room> rooms() {
        return new ArrayList<>(rooms.values());
    }

    public int roomCount() {
        return rooms.size();
    }

    private Room require(Player player) {
        Room room = findByPlayer(player);
        if (room == null) {
            throw new IllegalStateException("Bạn chưa ở trong phòng nào");
        }
        return room;
    }

    private void close(Room room) {
        GameSession session = room.getSession();
        if (session != null) {
            session.stop();
        }
        rooms.remove(room.getCode());
        ctx.log("Phòng " + room.getCode() + " đã đóng");
    }

    private void broadcastRoom(Room room) {
        room.broadcast(MessageType.ROOM_UPDATED, room.snapshot());
    }

    private String newCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                builder.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            code = builder.toString();
        } while (rooms.containsKey(code));
        return code;
    }
}
