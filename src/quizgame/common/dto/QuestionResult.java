package quizgame.common.dto;

import java.util.List;

public class QuestionResult {

    public int index;
    public String correctOption;
    public boolean allAnswered;
    public List<ScoreEntry> scores;

    public QuestionResult() {
    }

    public QuestionResult(int index, String correctOption, boolean allAnswered, List<ScoreEntry> scores) {
        this.index = index;
        this.correctOption = correctOption;
        this.allAnswered = allAnswered;
        this.scores = scores;
    }
}
