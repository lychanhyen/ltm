package quizgame.common.dto;

import java.util.List;

public class RoomState {

    public String code;
    public String host;
    public String state;
    public List<PlayerInfo> players;

    public RoomState() {
    }

    public RoomState(String code, String host, String state, List<PlayerInfo> players) {
        this.code = code;
        this.host = host;
        this.state = state;
        this.players = players;
    }
}
