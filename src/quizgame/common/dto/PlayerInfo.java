package quizgame.common.dto;

public class PlayerInfo {

    public String nickname;
    public int score;
    public boolean host;

    public PlayerInfo() {
    }

    public PlayerInfo(String nickname, int score, boolean host) {
        this.nickname = nickname;
        this.score = score;
        this.host = host;
    }
}
