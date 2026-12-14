package quizgame.common.dto;

import java.io.Serializable;

public class PlayerStat implements Serializable {

    private static final long serialVersionUID = 1L;

    public String nickname;
    public int totalScore;
    public int games;

    public PlayerStat() {
    }

    public PlayerStat(String nickname, int totalScore, int games) {
        this.nickname = nickname;
        this.totalScore = totalScore;
        this.games = games;
    }
}
