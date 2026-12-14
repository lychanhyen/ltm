package quizgame.common.dto;

public class GameStart {

    public int total;
    public int seconds;

    public GameStart() {
    }

    public GameStart(int total, int seconds) {
        this.total = total;
        this.seconds = seconds;
    }
}
