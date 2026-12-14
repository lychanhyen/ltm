package quizgame.common;

public class Message {

    public String type;
    public String data;

    public Message() {
    }

    public Message(String type, String data) {
        this.type = type;
        this.data = data;
    }
}
