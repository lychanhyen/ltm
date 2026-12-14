package quizgame.server.game;

import java.util.ArrayList;
import java.util.List;

import quizgame.common.dto.PlayerInfo;
import quizgame.common.dto.RoomState;

public class Room {

    public enum State {
        WAITING, PLAYING, FINISHED
    }

    private final String code;
    private final List<Player> players = new ArrayList<>();
    private State state = State.WAITING;
    private GameSession session;

    public Room(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public synchronized void add(Player player) {
        players.add(player);
    }

    public synchronized boolean addIfSpace(Player player, int max) {
        if (players.size() >= max) {
            return false;
        }
        players.add(player);
        return true;
    }

    public synchronized void remove(Player player) {
        players.removeIf(p -> p == player);
    }

    public synchronized boolean contains(Player player) {
        return players.stream().anyMatch(p -> p == player);
    }

    public synchronized List<Player> players() {
        return new ArrayList<>(players);
    }

    public synchronized int size() {
        return players.size();
    }

    public synchronized boolean isEmpty() {
        return players.isEmpty();
    }

    public synchronized Player host() {
        return players.isEmpty() ? null : players.get(0);
    }

    public synchronized boolean isHost(Player player) {
        return !players.isEmpty() && players.get(0) == player;
    }

    public synchronized State getState() {
        return state;
    }

    public synchronized void setState(State state) {
        this.state = state;
    }

    public synchronized GameSession getSession() {
        return session;
    }

    public synchronized void setSession(GameSession session) {
        this.session = session;
    }

    public void broadcast(String type, Object payload) {
        for (Player player : players()) {
            player.send(type, payload);
        }
    }

    public synchronized RoomState snapshot() {
        List<PlayerInfo> infos = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            infos.add(new PlayerInfo(player.nickname, player.score, i == 0));
        }
        String hostName = players.isEmpty() ? "" : players.get(0).nickname;
        return new RoomState(code, hostName, state.name(), infos);
    }
}
