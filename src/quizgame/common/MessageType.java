package quizgame.common;

public final class MessageType {

    public static final String LOGIN = "LOGIN";
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String CREATE_ROOM = "CREATE_ROOM";
    public static final String JOIN_ROOM = "JOIN_ROOM";
    public static final String LEAVE_ROOM = "LEAVE_ROOM";
    public static final String START_GAME = "START_GAME";
    public static final String ANSWER = "ANSWER";
    public static final String ANSWER_ACCEPTED = "ANSWER_ACCEPTED";
    public static final String PLAY_AGAIN = "PLAY_AGAIN";
    public static final String PING = "PING";
    public static final String PONG = "PONG";

    public static final String ROOM_UPDATED = "ROOM_UPDATED";
    public static final String GAME_STARTING = "GAME_STARTING";
    public static final String QUESTION = "QUESTION";
    public static final String QUESTION_RESULT = "QUESTION_RESULT";
    public static final String GAME_OVER = "GAME_OVER";
    public static final String NOTICE = "NOTICE";
    public static final String ERROR = "ERROR";

    private MessageType() {
    }
}
