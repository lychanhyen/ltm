package quizgame.server.game;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import quizgame.common.MessageType;
import quizgame.common.NetConfig;
import quizgame.common.dto.GameResult;
import quizgame.common.dto.GameStart;
import quizgame.common.dto.QuestionResult;
import quizgame.common.dto.QuestionView;
import quizgame.common.dto.ScoreEntry;
import quizgame.server.ServerContext;

public class GameSession {

    private final Room room;
    private final ServerContext ctx;
    private final List<Question> questions;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();

    private int index;
    private boolean accepting;
    private Question current;
    private int gameId;
    private long questionStartAt;
    private ScheduledFuture<?> timeoutTask;

    public GameSession(Room room, ServerContext ctx) {
        this.room = room;
        this.ctx = ctx;
        this.questions = ctx.questionService().pick(NetConfig.QUESTIONS_PER_GAME);
    }

    public void start() {
        if (questions.isEmpty()) {
            throw new IllegalStateException("Chưa có câu hỏi trong hệ thống");
        }
        room.setState(Room.State.PLAYING);
        try {
            gameId = ctx.gameDao().createGame(room.getCode(), questions.size(), room.size());
        } catch (SQLException e) {
            ctx.log("DB: không tạo được bản ghi trận đấu - " + e.getMessage());
        }
        room.broadcast(MessageType.GAME_STARTING, new GameStart(questions.size(), NetConfig.SECONDS_PER_QUESTION));
        nextQuestion();
    }

    public void submit(Player player, int questionIndex, String option) {
        synchronized (this) {
            if (!accepting || questionIndex != index || player.answered) {
                return;
            }
            if (!"ABCD".contains(option)) {
                return;
            }
            player.answered = true;
            player.chosen = option;
            if (option.equals(current.correctLetter())) {
                player.score += NetConfig.POINTS_PER_CORRECT;
                player.lastDelta = NetConfig.POINTS_PER_CORRECT;
            }
            player.send(MessageType.ANSWER_ACCEPTED, option);
            saveAnswer(player);
            if (allAnswered()) {
                endQuestion();
            }
        }
    }

    public void stop() {
        timer.shutdownNow();
    }

    private void nextQuestion() {
        if (index >= questions.size()) {
            finish();
            return;
        }
        index++;
        current = questions.get(index - 1);
        accepting = true;
        questionStartAt = System.currentTimeMillis();
        for (Player player : room.players()) {
            player.answered = false;
            player.chosen = null;
            player.lastDelta = 0;
        }
        QuestionView view = new QuestionView(index, questions.size(), current.content,
                current.options.clone(), NetConfig.SECONDS_PER_QUESTION);
        room.broadcast(MessageType.QUESTION, view);
        timeoutTask = timer.schedule(this::endQuestion, NetConfig.SECONDS_PER_QUESTION, TimeUnit.SECONDS);
    }

    private synchronized void endQuestion() {
        if (!accepting) {
            return;
        }
        accepting = false;
        if (timeoutTask != null) {
            timeoutTask.cancel(false);
        }
        for (Player player : room.players()) {
            if (!player.answered) {
                saveTimeout(player);
            }
        }
        boolean all = allAnswered();
        room.broadcast(MessageType.QUESTION_RESULT,
                new QuestionResult(index, current.correctLetter(), all, collectScores()));
        if (index < questions.size()) {
            timer.schedule(this::nextQuestion, NetConfig.REVEAL_DELAY_MS, TimeUnit.MILLISECONDS);
        } else {
            timer.schedule(this::finish, NetConfig.REVEAL_DELAY_MS, TimeUnit.MILLISECONDS);
        }
    }

    private synchronized void finish() {
        room.setState(Room.State.FINISHED);
        List<ScoreEntry> ranking = collectScores();
        try {
            ctx.gameDao().endGame(gameId, ranking.size(), ranking);
        } catch (SQLException e) {
            ctx.log("DB: không lưu được kết quả trận - " + e.getMessage());
        }
        room.broadcast(MessageType.GAME_OVER, new GameResult(gameId, ranking));
        ctx.announce("GAME_OVER|" + room.getCode());
        ctx.log("Kết thúc trận phòng " + room.getCode() + " - thắng: "
                + (ranking.isEmpty() ? "-" : ranking.get(0).nickname));
        timer.shutdown();
    }

    private boolean allAnswered() {
        for (Player player : room.players()) {
            if (!player.answered) {
                return false;
            }
        }
        return true;
    }

    private List<ScoreEntry> collectScores() {
        List<ScoreEntry> list = new ArrayList<>();
        for (Player player : room.players()) {
            list.add(new ScoreEntry(player.id, player.nickname, player.score, player.lastDelta));
        }
        list.sort(Comparator.comparingInt((ScoreEntry entry) -> entry.score).reversed());
        return list;
    }

    private void saveAnswer(Player player) {
        if (gameId <= 0) {
            return;
        }
        try {
            int ms = (int) (System.currentTimeMillis() - questionStartAt);
            boolean correct = player.chosen != null && player.chosen.equals(current.correctLetter());
            ctx.gameDao().saveAnswer(gameId, player.id, current.id, index, player.chosen, correct, ms);
        } catch (SQLException e) {
            ctx.log("DB: không lưu được đáp án - " + e.getMessage());
        }
    }

    private void saveTimeout(Player player) {
        if (gameId <= 0) {
            return;
        }
        try {
            int ms = (int) (System.currentTimeMillis() - questionStartAt);
            ctx.gameDao().saveAnswer(gameId, player.id, current.id, index, null, false, ms);
        } catch (SQLException e) {
            ctx.log("DB: không lưu được đáp án - " + e.getMessage());
        }
    }
}
