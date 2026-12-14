package quizgame.common.dto;

import java.util.List;

public class GameResult {

    public int gameId;
    public List<ScoreEntry> ranking;

    public GameResult() {
    }

    public GameResult(int gameId, List<ScoreEntry> ranking) {
        this.gameId = gameId;
        this.ranking = ranking;
    }
}
