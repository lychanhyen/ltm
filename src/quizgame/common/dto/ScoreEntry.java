package quizgame.common.dto;

public class ScoreEntry {

    public int playerId;
    public String nickname;
    public int score;
    public int delta;

    public ScoreEntry() {
    }

    public ScoreEntry(int playerId, String nickname, int score, int delta) {
        this.playerId = playerId;
        this.nickname = nickname;
        this.score = score;
        this.delta = delta;
    }
}
