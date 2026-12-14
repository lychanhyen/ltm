package quizgame.server.web;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import quizgame.common.NetConfig;
import quizgame.server.ServerContext;
import quizgame.server.game.Question;

public class HttpAdminServer {

    private static final String REALM = "Quiz Arena Admin";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ServerContext ctx;
    private final String csrfToken = Long.toHexString(RANDOM.nextLong()) + Long.toHexString(RANDOM.nextLong());
    private HttpServer server;

    public HttpAdminServer(ServerContext ctx) {
        this.ctx = ctx;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(NetConfig.HTTP_PORT), 0);
        server.createContext("/", this::dashboard);
        server.createContext("/questions", this::questions);
        server.createContext("/save", this::save);
        server.createContext("/delete", this::delete);
        server.createContext("/history", this::history);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void dashboard(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            unauthorized(exchange);
            return;
        }
        String body = "<div class='grid'>"
                + card("Người chơi online", String.valueOf(ctx.playerService().onlineCount()))
                + card("Phòng đang mở", String.valueOf(ctx.roomService().roomCount()))
                + card("Trận đã hoàn thành", safeGames())
                + card("Điểm cao nhất", safeBest())
                + "</div>"
                + "<div class='panel'><p>Server đang chạy. Câu hỏi lấy từ bảng <b>questions</b>, "
                + "kết quả lưu ở <b>games / game_players / player_answers</b>.</p>"
                + "<p><a class='act' href='/questions'>Quản lý câu hỏi</a> &nbsp;|&nbsp; "
                + "<a class='act' href='/history'>Xem lịch sử trận</a></p></div>";
        send(exchange, page("Tổng quan", body));
    }

    private void questions(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            unauthorized(exchange);
            return;
        }
        int editId = toInt(param(exchange, "edit"), 0);
        String error = param(exchange, "error");
        List<Question> list;
        Question editing = null;
        try {
            list = ctx.questionService().dbAll();
            if (editId > 0) {
                editing = ctx.questionService().find(editId);
            }
        } catch (Exception e) {
            send(exchange, page("Câu hỏi", "<div class='msg'>Không đọc được database: "
                    + esc(e.getMessage()) + "</div>"));
            return;
        }

        StringBuilder body = new StringBuilder();
        if (error != null) {
            body.append("<div class='msg'>").append(esc(error)).append("</div>");
        }
        body.append("<div class='panel'><form method='post' action='/save'>");
        body.append("<input type='hidden' name='id' value='").append(editing == null ? 0 : editing.id).append("'>");
        body.append("<input type='hidden' name='csrf' value='").append(csrfToken).append("'>");
        body.append("<label>Nội dung câu hỏi</label><input name='content' value='")
                .append(editing == null ? "" : esc(editing.content)).append("'>");
        body.append("<div class='two'>");
        for (int i = 0; i < 4; i++) {
            char upper = (char) ('A' + i);
            char lower = (char) ('a' + i);
            body.append("<div><label>Đáp án ").append(upper).append("</label><input name='")
                    .append(lower).append("' value='")
                    .append(editing == null ? "" : esc(editing.options[i])).append("'></div>");
        }
        body.append("</div>");
        body.append("<div class='two'>");
        body.append("<div><label>Chủ đề</label><input name='topic' value='")
                .append(editing == null ? "Lập trình mạng" : esc(editing.topic)).append("'></div>");
        body.append("<div><label>Đáp án đúng</label><select name='correct'>");
        for (int i = 0; i < 4; i++) {
            String letter = String.valueOf((char) ('A' + i));
            String selected = editing != null && editing.correctIndex == i ? " selected" : "";
            body.append("<option value='").append(letter).append("'").append(selected).append(">")
                    .append(letter).append("</option>");
        }
        body.append("</select></div></div>");
        body.append("<br><button>").append(editing == null ? "Thêm câu hỏi" : "Cập nhật câu hỏi").append("</button>");
        if (editing != null) {
            body.append(" &nbsp; <a class='act' href='/questions'>Hủy</a>");
        }
        body.append("</form></div>");

        body.append("<div class='panel'><table><tr><th>#</th><th>Nội dung</th><th>Chủ đề</th>"
                + "<th>Đúng</th><th></th></tr>");
        for (Question q : list) {
            body.append("<tr><td>").append(q.id).append("</td><td>").append(esc(cut(q.content, 70)))
                    .append("</td><td>").append(esc(q.topic)).append("</td><td>")
                    .append(q.correctLetter()).append("</td><td><a class='act' href='/questions?edit=")
                    .append(q.id).append("'>Sửa</a> &nbsp; ")
                    .append("<form class='inline' method='post' action='/delete'>")
                    .append("<input type='hidden' name='id' value='").append(q.id).append("'>")
                    .append("<input type='hidden' name='csrf' value='").append(csrfToken).append("'>")
                    .append("<button class='del' type='submit'>Xóa</button></form></td></tr>");
        }
        body.append("</table></div>");

        send(exchange, page("Quản lý câu hỏi (" + list.size() + " câu)", body.toString()));
    }

    private void save(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            unauthorized(exchange);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            methodNotAllowed(exchange, "POST");
            return;
        }
        Map<String, String> form = parseQuery(new String(exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8));
        if (!csrfValid(form)) {
            forbidden(exchange, "Yêu cầu không hợp lệ (thiếu hoặc sai CSRF token)");
            return;
        }
        Question question = new Question();
        question.id = toInt(form.get("id"), 0);
        question.content = clean(form.get("content"));
        question.options = new String[] {
                clean(form.get("a")), clean(form.get("b")), clean(form.get("c")), clean(form.get("d"))
        };
        String correct = clean(form.get("correct")).toUpperCase();
        question.correctIndex = correct.isEmpty() ? 0
                : Math.max(0, Math.min(3, correct.charAt(0) - 'A'));
        question.topic = clean(form.get("topic")).isEmpty() ? "Khác" : clean(form.get("topic"));

        if (question.content.isEmpty() || question.options[0].isEmpty() || question.options[1].isEmpty()
                || question.options[2].isEmpty() || question.options[3].isEmpty()) {
            redirect(exchange, "/questions?error=" + encode("Vui lòng nhập đủ nội dung và 4 đáp án"));
            return;
        }
        try {
            ctx.questionService().save(question);
            ctx.log("Web: lưu câu hỏi #" + question.id);
            redirect(exchange, "/questions");
        } catch (Exception e) {
            send(exchange, page("Lỗi", "<div class='msg'>Không lưu được: " + esc(e.getMessage())
                    + "</div><p><a class='act' href='/questions'>Quay lại</a></p>"));
        }
    }

    private void delete(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            unauthorized(exchange);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            methodNotAllowed(exchange, "POST");
            return;
        }
        Map<String, String> form = parseQuery(new String(exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8));
        if (!csrfValid(form)) {
            forbidden(exchange, "Yêu cầu không hợp lệ (thiếu hoặc sai CSRF token)");
            return;
        }
        int id = toInt(form.get("id"), 0);
        try {
            if (id > 0) {
                ctx.questionService().delete(id);
                ctx.log("Web: xóa câu hỏi #" + id);
            }
            redirect(exchange, "/questions");
        } catch (Exception e) {
            send(exchange, page("Lỗi", "<div class='msg'>Không xóa được: " + esc(e.getMessage())
                    + "</div><p><a class='act' href='/questions'>Quay lại</a></p>"));
        }
    }

    private void history(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            unauthorized(exchange);
            return;
        }
        StringBuilder body = new StringBuilder();
        try {
            List<String[]> rows = ctx.gameDao().recentGames(20);
            body.append("<div class='panel'><table><tr><th>Phòng</th><th>Số người</th>"
                    + "<th>Kết thúc</th><th>Người thắng</th><th>Điểm</th></tr>");
            for (String[] row : rows) {
                body.append("<tr><td>").append(esc(row[0])).append("</td><td>").append(esc(row[1]))
                        .append("</td><td>").append(esc(row[2])).append("</td><td>")
                        .append(esc(row[3])).append("</td><td>").append(esc(row[4]))
                        .append("</td></tr>");
            }
            body.append("</table><p>Hiển thị ").append(rows.size()).append(" trận gần nhất.</p></div>");
        } catch (Exception e) {
            body.append("<div class='msg'>Không đọc được database: ").append(esc(e.getMessage()))
                    .append("</div>");
        }
        send(exchange, page("Lịch sử trận đấu", body.toString()));
    }

    private String safeGames() {
        try {
            return String.valueOf(ctx.gameDao().totalGames());
        } catch (Exception e) {
            return "?";
        }
    }

    private String safeBest() {
        try {
            return String.valueOf(ctx.gameDao().bestScore());
        } catch (Exception e) {
            return "?";
        }
    }

    private String card(String key, String value) {
        return "<div class='card'><div class='k'>" + esc(key) + "</div><div class='v'>"
                + esc(value) + "</div></div>";
    }

    private String page(String title, String body) {
        String template = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Quiz Arena Admin</title>
                <style>
                * { box-sizing: border-box; }
                body { margin: 0; font-family: 'Segoe UI', Tahoma, sans-serif; background: #12121f; color: #e8e9f3; }
                header { padding: 16px 28px; background: #1b1b2e; display: flex; align-items: center; gap: 26px; border-bottom: 1px solid #2d2d47; }
                header h1 { font-size: 18px; margin: 0; color: #a78bfa; letter-spacing: 1px; }
                nav a { color: #94a3b8; text-decoration: none; margin-right: 16px; font-size: 14px; }
                nav a:hover { color: #22d3ee; }
                main { padding: 24px 28px; max-width: 1100px; }
                h2 { margin-top: 0; font-size: 22px; }
                .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
                .card { background: #24243a; border-radius: 14px; padding: 18px 20px; border: 1px solid #2f2f4d; }
                .card .k { color: #94a3b8; font-size: 12px; text-transform: uppercase; letter-spacing: 0.6px; }
                .card .v { font-size: 30px; font-weight: 700; margin-top: 6px; color: #22d3ee; }
                table { width: 100%; border-collapse: collapse; font-size: 14px; }
                th, td { text-align: left; padding: 10px 12px; border-bottom: 1px solid #2d2d47; }
                th { color: #94a3b8; font-size: 12px; text-transform: uppercase; }
                tr:hover td { background: #1e1e33; }
                input, select { background: #12121f; color: #e8e9f3; border: 1px solid #3a3a5c; border-radius: 9px; padding: 10px 12px; font-size: 14px; width: 100%; }
                label { display: block; font-size: 13px; color: #94a3b8; margin: 12px 0 6px; }
                button { background: #7c5cff; color: white; border: 0; border-radius: 9px; padding: 11px 24px; font-size: 14px; font-weight: 600; cursor: pointer; }
                button:hover { background: #9478ff; }
                a.act { color: #22d3ee; text-decoration: none; font-size: 13px; }
                a.del { color: #f87171; text-decoration: none; font-size: 13px; }
                form.inline { display: inline; margin: 0; }
                button.del { background: none; border: 0; color: #f87171; font-size: 13px; padding: 0; cursor: pointer; }
                .panel { background: #24243a; border: 1px solid #2f2f4d; border-radius: 14px; padding: 20px 22px; margin-top: 22px; }
                .two { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
                .msg { background: #3b1d2b; color: #fca5a5; border: 1px solid #7f1d1d; padding: 12px 16px; border-radius: 10px; margin-bottom: 16px; }
                </style>
                </head>
                <body>
                <header>
                  <h1>QUIZ ARENA ADMIN</h1>
                  <nav><a href="/">Tổng quan</a><a href="/questions">Câu hỏi</a><a href="/history">Lịch sử trận</a></nav>
                </header>
                <main>
                <h2>__TITLE__</h2>
                __BODY__
                </main>
                </body>
                </html>
                """;
        return template.replace("__TITLE__", esc(title)).replace("__BODY__", body);
    }

    private void send(HttpExchange exchange, String html) throws IOException {
        byte[] data = html.getBytes(StandardCharsets.UTF_8);
        securityHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }

    private void redirect(HttpExchange exchange, String location) throws IOException {
        securityHeaders(exchange);
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private void sendStatus(HttpExchange exchange, int status, String message) throws IOException {
        byte[] data = ("<!DOCTYPE html><html lang=\"vi\"><head><meta charset=\"utf-8\"><title>"
                + status + "</title></head><body><h1>" + status + "</h1><p>" + esc(message)
                + "</p><p><a href=\"/\">Quay lại</a></p></body></html>").getBytes(StandardCharsets.UTF_8);
        securityHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }

    private void unauthorized(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("WWW-Authenticate",
                "Basic realm=\"" + REALM + "\", charset=\"UTF-8\"");
        sendStatus(exchange, 401, "Cần đăng nhập quản trị");
    }

    private void forbidden(HttpExchange exchange, String message) throws IOException {
        sendStatus(exchange, 403, message);
    }

    private void methodNotAllowed(HttpExchange exchange, String allow) throws IOException {
        exchange.getResponseHeaders().set("Allow", allow);
        sendStatus(exchange, 405, "Phương thức không được hỗ trợ");
    }

    private void securityHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
        exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'");
    }

    private boolean authorized(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return false;
        }
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()),
                    StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return false;
        }
        int colon = decoded.indexOf(':');
        if (colon < 0) {
            return false;
        }
        boolean user = constantTimeEquals(decoded.substring(0, colon), NetConfig.ADMIN_USER);
        boolean password = constantTimeEquals(decoded.substring(colon + 1), NetConfig.ADMIN_PASSWORD);
        return user & password;
    }

    private boolean csrfValid(Map<String, String> form) {
        String token = form.get("csrf");
        return token != null && constantTimeEquals(token, csrfToken);
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8));
    }

    private String param(HttpExchange exchange, String name) {
        return parseQuery(exchange.getRequestURI().getRawQuery()).get(name);
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return map;
        }
        for (String pair : query.split("&")) {
            int index = pair.indexOf('=');
            if (index < 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, index), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(index + 1), StandardCharsets.UTF_8);
            map.put(key, value);
        }
        return map;
    }

    private String encode(String text) {
        return java.net.URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private String clean(String text) {
        return text == null ? "" : text.trim();
    }

    private int toInt(String text, int fallback) {
        if (text == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private String cut(String text, int max) {
        if (text == null || text.length() <= max) {
            return text == null ? "" : text;
        }
        return text.substring(0, max) + "...";
    }

    private String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
