package quizgame.server.game;

public class Question {

    public int id;
    public String content;
    public String topic;
    public String[] options = new String[4];
    public int correctIndex;

    public Question() {
    }

    public String correctLetter() {
        return String.valueOf((char) ('A' + correctIndex));
    }
}
