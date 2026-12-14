package quizgame.common.dto;

public class QuestionView {

    public int index;
    public int total;
    public String content;
    public String[] options;
    public int seconds;

    public QuestionView() {
    }

    public QuestionView(int index, int total, String content, String[] options, int seconds) {
        this.index = index;
        this.total = total;
        this.content = content;
        this.options = options;
        this.seconds = seconds;
    }
}
