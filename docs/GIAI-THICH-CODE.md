# TÀI LIỆU HỌC CODE & VẤN ĐÁP — QUIZ ARENA

> Mục đích: hiểu **toàn bộ code** đủ để tự tin trả lời thầy, không học vẹt.
> Thứ tự học hiệu quả: mục 1 (bản đồ) → mục 2 (vòng đời 1 trận) → mục 4 (nguồn câu hỏi — câu chắc chắn bị hỏi)
> → mục 3 (các khối code) → mục 5 (bộ câu hỏi vấn đáp) → mục 6 (bài tập sửa thử).

---

## 1. Bản đồ 49 file — nhìn 1 lần là biết file nào làm gì

### Gói `quizgame.common` (13 file) — dùng chung cho cả client và server

| File | Nhiệm vụ |
|---|---|
| `NetConfig` | Hằng số: cổng 5050/5051/5052/8080/1099/1100, max 5 người, 10 câu, 15s, 100 điểm, cờ bật/tắt dịch vụ, tài khoản admin web (`admin`/`admin123`), hàm lấy IP LAN |
| `Message` | 2 trường `type`, `data` — một gói tin ở dạng object |
| `MessageType` | 18 hằng chuỗi tên lệnh (`LOGIN`, `QUESTION`…) → tránh gõ sai chuỗi |
| `JsonCodec` | Chuyển object ⇄ chuỗi JSON, `decode` trả `Message`, `payload` trả object cụ thể |
| `dto/PlayerInfo` | 1 dòng trong phòng chờ: nickname, score, host |
| `dto/RoomState` | Ảnh chụp phòng: code, host, state, danh sách người |
| `dto/QuestionView` | Câu hỏi gửi xuống client: index, total, content, 4 options, seconds |
| `dto/QuestionResult` | Kết quả 1 câu: index, correctOption, allAnswered, danh sách điểm |
| `dto/ScoreEntry` | 1 dòng xếp hạng: playerId, nickname, score, delta |
| `dto/GameResult` | Kết quả cuối: gameId + ranking |
| `dto/GameStart` | Trận bắt đầu: total, seconds |
| `dto/Notice` | 1 câu thông báo/lỗi |
| `dto/PlayerStat` | Thống kê 1 người cho RMI (phải `implements Serializable`) |

### Gói `quizgame.rmi` (1 file)

| File | Nhiệm vụ |
|---|---|
| `StatsService` | Interface `extends Remote`: `totalGames()`, `bestScore()`, `topPlayers(limit)` |

### Gói `quizgame.server` (20 file)

| File | Nhiệm vụ |
|---|---|
| `ServerMain` | `main`: set Look&Feel → tạo `ServerContext` → mở `ServerFrame` → chạy `ctx.start()` trong thread riêng |
| `ServerContext` | "Nhạc trưởng": tạo service/DAO, khởi động TCP/UDP/Multicast/HTTP/RMI, hàm `log()`, `announce()` |
| `net/TcpServer` | `ServerSocket(5050).accept()` trong vòng lặp, mỗi socket → 1 thread `ClientHandler` |
| `net/ClientHandler` | 1 phiên client: đọc dòng → `switch` 8 lệnh → gọi service; `send()` đồng bộ; LOGIN lần 2 trên cùng socket bị từ chối; `close()` → logout |
| `net/UdpDiscoveryService` | Nhận `QUIZ_DISCOVER` ở UDP 5051, trả IP + cổng TCP/HTTP |
| `net/MulticastNotifier` | Gửi `QUIZ_NOTICE|...` tới nhóm 230.0.0.1:5052, TTL=1 |
| `game/Room` | Danh sách người + trạng thái + `GameSession`; mọi thao tác `synchronized`; `addIfSpace(player, max)` kiểm tra sức chứa và thêm người trong cùng một khoá; `snapshot()` tạo DTO |
| `game/Player` | nickname, id DB, điểm, cờ `answered`, đáp án đã chọn, `handler` để gửi |
| `game/Question` | Câu hỏi nội bộ (có `correctIndex`) + `correctLetter()` |
| `game/GameSession` | **Trái tim**: timer 15s, nhận đáp án, chấm điểm, công bố, kết thúc, lưu DB |
| `service/PlayerService` | Đăng nhập (regex 2–16 ký tự), chống trùng tên, đếm online, logout |
| `service/RoomService` | Tạo/ vào/ rời phòng, bắt đầu trận, chơi lại, tìm phòng theo người; `join()` kiểm tra hợp lệ **trước** rồi mới tách khỏi phòng cũ |
| `service/QuestionService` | Nạp câu hỏi từ DB, `shuffle` + bốc 10, 12 câu dự phòng khi mất DB |
| `service/StatsServiceImpl` | Cài RMI: export cổng 1100, registry 1099, đọc thống kê từ `GameDao` |
| `dao/Database` | URL/ user/ password MySQL, `getConnection()`, `check()` |
| `dao/QuestionDao` | CRUD `questions` (xoá mềm `is_active=0`) |
| `dao/PlayerDao` | `upsert` theo nickname, trả id |
| `dao/GameDao` | Tạo trận, kết thúc trận (cập nhật `player_count` theo số người lúc kết thúc), lưu từng đáp án (`question_id=NULL` nếu là câu dự phòng), thống kê, lịch sử |
| `web/HttpAdminServer` | Web admin bằng `com.sun.net.httpserver`: `/`, `/questions`, `/save`, `/delete`, `/history`; HTTP Basic Auth mọi route, CSRF token cho form, `/save` `/delete` chỉ nhận POST, `esc()` escape cả dấu nháy đơn |
| `ui/ServerFrame` | Cửa sổ server: thẻ IP/cổng/số online/phòng, vùng log, nút mở web |

### Gói `quizgame.client` (15 file)

| File | Nhiệm vụ |
|---|---|
| `ClientMain` | `main`: mở `MainFrame` |
| `GameClient` | Mở socket, gửi JSON, thread `ServerListener`, cờ `connected` |
| `ServerListener` | Vòng `readLine()` → `listener.onMessage()` |
| `ServerFinder` | UDP broadcast + loopback để tìm IP server trong LAN |
| `MulticastListener` | Join nhóm multicast, đẩy thông báo cho UI |
| `ui/MainFrame` | `CardLayout` 6 màn hình + `implements GameClient.Listener` (nhận message, điều hướng) |
| `ui/HomePanel` | Trang chủ, nút chơi / xếp hạng / hướng dẫn |
| `ui/ConnectPanel` | Nhập nickname + IP + cổng, nút tìm server LAN |
| `ui/LobbyPanel` | Tạo phòng / nhập mã 6 ký tự |
| `ui/WaitingPanel` | Phòng chờ: mã phòng, danh sách người, nút bắt đầu (chỉ host) |
| `ui/QuizPanel` | Câu hỏi, 4 nút đáp án, thanh thời gian, điểm |
| `ui/ResultPanel` | Bảng xếp hạng cuối trận, chơi lại / rời phòng |
| `ui/StatsDialog` | Gọi RMI lấy thống kê, hiển thị top 10 |
| `ui/theme/UiTheme` | Màu, font, helper tạo label/field/card |
| `ui/theme/RoundButton` | Nút bo góc, tự vẽ bằng `paintComponent` |

---

## 2. Vòng đời một trận — 9 bước, chỉ rõ class.method

```
1. Bật server      ServerMain.main → ServerContext.start
                   → Database.check()  (in "Kết nối MySQL: OK")
                   → TcpServer.start() → acceptLoop() [thread tcp-accept]
                   → UdpDiscoveryService / MulticastNotifier / HttpAdminServer / StatsServiceImpl.start()

2. Client kết nối  ConnectPanel.connect → GameClient.connect(host,5050)
                   → socket + 2 stream UTF-8 + thread ServerListener
                   → gửi LOGIN {nickname}

3. Đăng nhập       ClientHandler.login → nếu socket đã có player: trả ERROR, giữ phiên cũ
                   → PlayerService.login → kiểm regex 2–16, kiểm trùng (lowercase)
                   → PlayerDao.upsert → Player → trả LOGIN_OK → MainFrame.show(LOBBY)

4. Tạo / vào phòng CREATE_ROOM → RoomService.create → sinh mã 6 ký tự → Room.add(host)
                   JOIN_ROOM {code} → RoomService.join: chuẩn hoá mã → kiểm tồn tại
                   → kiểm phòng hiện tại (trùng / đang PLAYING) → kiểm phòng đích WAITING
                   → Room.addIfSpace(max 5): chỉ khi thêm được mới tách khỏi phòng cũ
                   → broadcast ROOM_UPDATED = room.snapshot() → WaitingPanel.update()

5. Bắt đầu        START_GAME → RoomService.start
                   → kiểm isHost, state==WAITING, size>=2
                   → new GameSession(room, ctx)  (bốc 10 câu ngay trong constructor)
                   → session.start(): state=PLAYING, GameDao.createGame, broadcast GAME_STARTING, nextQuestion()

6. Mỗi câu         nextQuestion(): index++, reset cờ answered, broadcast QUESTION
                   → schedule(endQuestion, 15s)
                   client bấm → ANSWER {index, option} → RoomService.answer → GameSession.submit
                   → đúng thì +100, gửi ANSWER_ACCEPTED, ghi player_answers
                   → đáp án đến sau khi câu đã đóng (accepting=false) bị bỏ, không ghi DB
                   → tất cả trả lời → endQuestion() ngay (không đợi hết 15s)

7. Công bố         endQuestion(): accepting=false, ghi đáp án rỗng cho người không trả lời
                   → broadcast QUESTION_RESULT {correctOption, allAnswered, scores}
                   → schedule(nextQuestion hoặc finish, 3.5s)

8. Kết thúc        finish(): state=FINISHED, GameDao.endGame (games.ended_at + player_count = số người
                   còn lại lúc kết thúc + game_players)
                   → broadcast GAME_OVER {gameId, ranking} → ResultPanel
                   → ctx.announce("GAME_OVER|mã phòng") qua Multicast → timer.shutdown()

9. Chơi lại        PLAY_AGAIN → RoomService.playAgain → dừng session cũ, score=0, state=WAITING
                   → broadcast ROOM_UPDATED → mọi người về WaitingPanel
```

---

## 3. Các khối code cốt lõi (đọc kèm file để hiểu dòng nào làm gì)

### 3.1 `TcpServer` — 1 thread cho mỗi client

```java
while (running) {
    Socket socket = serverSocket.accept();          // chặn tới khi có client
    ClientHandler handler = new ClientHandler(socket, ctx);
    Thread thread = new Thread(handler, "client-" + counter);
    thread.setDaemon(true);                         // JVM thoát được khi đóng cửa sổ
    thread.start();
}
```

- `accept()` **chặn** → phải nằm trong thread riêng, nếu không sẽ treo GUI.
- `setDaemon(true)`: thread nền, không giữ JVM sống → bấm X là thoát sạch.

### 3.2 `ClientHandler` — bộ định tuyến lệnh

```java
if (player == null && !MessageType.LOGIN.equals(message.type)) {
    sendError("Bạn phải đăng nhập trước"); close(); return;   // chặn dùng lậu
}
switch (message.type) {
    case MessageType.LOGIN -> login(message);
    case MessageType.CREATE_ROOM -> ctx.roomService().create(player);
    ...
}
catch (IllegalArgumentException | IllegalStateException e) { sendError(e.getMessage()); }
```

- Lỗi **nghiệp vụ** (trùng tên, phòng đầy) → trả `ERROR` và **giữ kết nối**.
- Lỗi **hệ thống** → log + `ERROR` chung, không lộ stacktrace cho client.
- `login()` kiểm tra `player != null` trước khi xử lý: LOGIN lần hai trên **cùng socket** bị từ chối
  bằng `ERROR "Bạn đã đăng nhập với nickname \"...\""`, không ghi đè `player` và không chiếm thêm nickname.
  Chỉ khi socket đóng (`close()` → `logout`) thì nickname cũ mới được giải phóng.

### 3.3 `send()` đồng bộ — vì sao cần?

```java
public void send(String type, Object payload) {
    synchronized (out) {                    // nhiều thread cùng ghi 1 socket
        out.println(JsonCodec.encode(type, payload));
        out.flush();
    }
}
```

Có **2 nguồn ghi**: thread `ClientHandler` (trả lời lệnh) và thread timer của `GameSession` (gửi câu hỏi).
Không đồng bộ → 2 JSON bị trộn, client parse lỗi.

### 3.4 `JsonCodec` — giao thức 1 dòng JSON

```java
public static String encode(String type, Object payload) {
    JsonObject root = new JsonObject();
    root.addProperty("type", type);
    root.add("data", GSON.toJsonTree(payload == null ? new JsonObject() : payload));
    return GSON.toJson(root);
}
```

- Mỗi message = 1 dòng → dùng `readLine()`/`println()` là tách được gói, **không cần tự đếm byte**.
- `decode` trả `Message` (data để dạng chuỗi), `payload(msg, Class)` mới parse thành DTO.
- Vì sao không dùng `ObjectOutputStream`: phụ thuộc `serialVersionUID`, khó debug, không đọc được bằng mắt.

### 3.5 `PlayerService.login` — chuẩn hoá + chống trùng

```java
String name = nickname.trim().replaceAll("\\s+", " ");        // "  An  " → "An"
if (!name.matches("[\\p{L}0-9 _]{2,16}")) throw new IllegalArgumentException(...);
String key = name.toLowerCase(Locale.ROOT);                    // An = an = AN
if (online.putIfAbsent(key, player) != null) throw ...;        // nguyên tử, chống race
```

- `\p{L}` cho phép **chữ có dấu tiếng Việt**.
- `putIfAbsent` là thao tác nguyên tử của `ConcurrentHashMap` → 2 người bấm cùng lúc cũng chỉ 1 người vào.
- Đăng nhập vẫn thành công nếu DB chết: `playerDao.upsert` bọc `try/catch`, id = 0.

### 3.6 `Room` — dữ liệu phòng và ảnh chụp

```java
public synchronized RoomState snapshot() {
    List<PlayerInfo> infos = new ArrayList<>();
    for (int i = 0; i < players.size(); i++)
        infos.add(new PlayerInfo(players.get(i).nickname, players.get(i).score, i == 0));  // i==0 là host
    return new RoomState(code, players.isEmpty() ? "" : players.get(0).nickname, state.name(), infos);
}
```

- **Host = phần tử đầu tiên** → chủ phòng thoát thì quyền tự chuyển, không cần biến `hostId`.
- `broadcast()` lặp trên `players()` (bản copy) → tránh `ConcurrentModificationException` khi có người rời giữa lúc gửi.

#### Thêm người nguyên tử: `Room.addIfSpace`

```java
public synchronized boolean addIfSpace(Player player, int max) {
    if (players.size() >= max) {
        return false;              // đầy -> không thêm
    }
    players.add(player);           // kiểm tra và thêm trong CÙNG một khoá
    return true;
}
```

Nếu tách thành `if (room.size() < max) room.add(player)` ở ngoài thì hai client join cùng lúc có thể cùng
qua bước kiểm tra rồi cùng thêm → vượt 5 người. `addIfSpace` gộp kiểm tra + thêm vào một phương thức
`synchronized`, nên sức chứa luôn được giữ đúng.

#### `RoomService.join` — kiểm tra trước, rời phòng cũ sau

```java
public Room join(String code, Player player) {
    String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    Room target = rooms.get(normalized);                        // 1. mã phòng tồn tại?
    if (target == null) throw new IllegalArgumentException("Mã phòng không tồn tại");
    Room current = findByPlayer(player);
    if (current == target) throw new IllegalStateException("Bạn đã ở trong phòng này");
    if (current != null && current.getState() == Room.State.PLAYING)
        throw new IllegalStateException("Không thể đổi phòng khi trận đấu đang diễn ra");
    if (target.getState() != Room.State.WAITING)
        throw new IllegalStateException("Phòng đã bắt đầu chơi");
    if (!target.addIfSpace(player, NetConfig.MAX_PLAYERS))
        throw new IllegalStateException("Phòng đã đủ " + NetConfig.MAX_PLAYERS + " người");
    if (current != null) detach(current, player);               // 2. chỉ rời phòng cũ khi đã vào được phòng mới
    broadcastRoom(target);
    return target;
}
```

- Thứ tự cố ý: **kiểm tra tất cả điều kiện trước**, chỉ `detach()` khỏi phòng cũ sau khi
  `addIfSpace()` thành công. Vì vậy gõ sai mã, join phòng đầy hay join khi phòng đích đã bắt đầu
  → báo lỗi và **giữ nguyên phòng cũ**, không còn bị "đá" ra ngoài.
- Chỉ chặn đổi phòng khi phòng hiện tại đang `PLAYING`; phòng `FINISHED` vẫn đổi được.
- `leave()` và `join()` dùng chung `detach()`: rời phòng, đóng phòng nếu rỗng, ngược lại broadcast trạng thái mới.
- Lưu ý: `RoomService.create()` vẫn gọi `leave()` trước khi tạo phòng, nên **tạo phòng mới từ phòng đang
  `PLAYING` vẫn rời trận** — hành vi cũ, chưa thuộc phạm vi sửa P0.

### 3.7 `GameSession.submit` — chấm điểm & chống trả lời trùng

```java
synchronized (this) {
    if (!accepting || questionIndex != index || player.answered) return;  // 3 lớp chặn
    if (!"ABCD".contains(option)) return;
    player.answered = true;
    player.chosen = option;
    if (option.equals(current.correctLetter())) { player.score += 100; player.lastDelta = 100; }
    player.send(MessageType.ANSWER_ACCEPTED, option);
    saveAnswer(player);
    if (allAnswered()) endQuestion();
}
```

3 lớp chặn: (1) câu đã đóng, (2) gói của câu cũ, (3) người này đã trả lời.
`option` phải nằm trong `"ABCD"` nên client không thể gửi `"Z"` hay chuỗi lạ.

### 3.8 `GameSession` — máy đếm giờ

```java
timer = Executors.newSingleThreadScheduledExecutor();
timeoutTask = timer.schedule(this::endQuestion, 15, TimeUnit.SECONDS);   // hết giờ
timer.schedule(this::nextQuestion, 3500, TimeUnit.MILLISECONDS);        // nghỉ xem đáp án
```

- Vì sao không `Thread.sleep(15s)`: sẽ **chiếm 1 thread** và không huỷ được. Ở đây khi mọi người trả lời xong
  thì `timeoutTask.cancel(false)` → chuyển câu ngay, không phải chờ đủ 15 giây.
- `accepting` là **cờ trạng thái câu hỏi**, khác `allAnswered` (dữ liệu tức thời).

### 3.9 `GameDao` — ghi DB an toàn

```java
String sql = "INSERT INTO player_answers (...) VALUES (?,?,?,?,?,?,?) "
           + "ON DUPLICATE KEY UPDATE chosen_option=VALUES(chosen_option), ...";
```

- **Đáp án hợp lệ** được ghi ngay khi `submit()` nhận (còn `accepting=true`). Khoá UNIQUE
  `(game_id, player_id, question_index)` + `ON DUPLICATE KEY UPDATE` để lần ghi trùng không ném lỗi.
- **Hết 15 giây**, người chưa trả lời được `saveTimeout()` ghi một dòng `chosen_option = NULL, is_correct = 0`.
- **Đáp án đến muộn bị bỏ:** `endQuestion()` đặt `accepting=false`; `submit()` kiểm tra cờ này và `return`
  ngay, nên đáp án sau thời hạn **không được ghi nhận**, không tạo và không cập nhật dòng nào.
  (Không còn cơ chế "đáp án muộn ghi đè cùng khoá" như mô tả cũ.)
- **Câu hỏi dự phòng:** khi `questionId <= 0` (12 câu hard-code không có trong bảng `questions`),
  `saveAnswer` ghi `question_id = NULL` thay vì `0`. Nhờ vậy không vi phạm khoá ngoại `fk_pa_question`
  và **toàn bộ đáp án của trận không bị mất**. Cột `question_id` vì thế phải cho phép `NULL`
  (xem `sql/quiz_game.sql` và `sql/migrate-p0.sql`).
- **Kết thúc trận:** `endGame(gameId, playerCount, ranking)` cập nhật
  `games.ended_at = NOW(), player_count = ?` với `playerCount = ranking.size()` — tức số người **thực tế
  còn lại lúc kết thúc**, không phải số người lúc bắt đầu. Sau đó mới ghi `game_players` theo thứ hạng.
- Toàn bộ gọi DAO trong `GameSession` đều `try/catch + log` → **theo thiết kế**, DB lỗi không làm sập trận
  (điểm tính trong RAM). Việc **tắt MySQL giữa trận chưa được kiểm thử thực tế**, nên chỉ được trình bày là
  suy luận từ code. Lưu ý: trận cũ đã ghi trước bản sửa **không được cập nhật hồi tố** `player_count`.

### 3.10 `QuestionService.pick` — bốc đề

```java
public List<Question> pick(int count) {
    List<Question> all = new ArrayList<>(loadAll());
    Collections.shuffle(all);                       // trộn
    return all.size() > count ? new ArrayList<>(all.subList(0, count)) : all;
}
```

`loadAll()`: đọc bảng `questions WHERE is_active = 1`; nếu lỗi/rỗng → 12 câu `FALLBACK` hard-code + log cảnh báo.

### 3.11 `ServerFinder` — UDP discovery

```java
socket.setSoTimeout(1500);
socket.setBroadcast(true);
socket.send(new DatagramPacket(req, req.length, InetAddress.getByName("255.255.255.255"), 5051));
socket.send(new DatagramPacket(req, req.length, InetAddress.getLoopbackAddress(), 5051));  // cùng máy
socket.receive(reply);       // "QUIZ_SERVER|Quiz Arena|192.168.88.69|5050|8080"
```

- Gửi **2 nơi**: broadcast cho LAN, loopback cho trường hợp chạy chung máy (broadcast có thể bị card mạng bỏ qua).
- `setSoTimeout` để không treo vô hạn khi không có server.

### 3.12 `MulticastNotifier` / `MulticastListener`

```java
socket = new MulticastSocket();
socket.setTimeToLive(1);                 // chỉ trong LAN
socket.send(new DatagramPacket(data, len, InetAddress.getByName("230.0.0.1"), 5052));
// client:
socket = new MulticastSocket(5052);
socket.joinGroup(InetAddress.getByName("230.0.0.1"));   // chỉ nhận gói của nhóm này
```

Multicast = 1 gói tới **nhóm người đăng ký**, không làm phiền cả mạng như broadcast.

### 3.13 `HttpAdminServer` — web admin bằng JDK

```java
server = HttpServer.create(new InetSocketAddress(8080), 0);
server.createContext("/", this::dashboard);
server.createContext("/questions", this::questions);
server.createContext("/save", this::save);       // POST form
server.createContext("/delete", this::delete);
server.createContext("/history", this::history);
server.setExecutor(Executors.newFixedThreadPool(4));
```

- Không cần Tomcat: `com.sun.net.httpserver` có sẵn trong JDK.
- `redirect()` trả 302 sau khi lưu/xoá (tránh F5 gửi lại form).
- **HTTP Basic Auth cho mọi route:** `dashboard`, `questions`, `save`, `delete`, `history` đều gọi
  `authorized(exchange)` trước khi xử lý. Thiếu/sai thông tin → `401` kèm
  `WWW-Authenticate: Basic realm="Quiz Arena Admin", charset="UTF-8"`. Tài khoản lấy từ
  `NetConfig.ADMIN_USER` / `ADMIN_PASSWORD` (mặc định `admin` / `admin123`, đổi bằng
  `-Dquiz.admin.user=... -Dquiz.admin.password=...`); so sánh bằng `MessageDigest.isEqual` (constant-time).
- **CSRF token:** `csrfToken` sinh từ `SecureRandom` một lần khi server chạy, nhúng vào hidden field
  `csrf` của form thêm/sửa/xoá. POST thiếu hoặc sai token → `403`.
- **Chỉ POST:** `/save` và `/delete` kiểm `exchange.getRequestMethod()`; gọi bằng GET → `405` +
  header `Allow: POST`. Nút xoá là `<form method="post">` + `<button>`, không còn link GET.
- **Chống XSS:** `esc()` thay `& < > "` **và cả dấu nháy đơn `'` → `&#39;`**, vì nhiều attribute HTML
  được dựng bằng nháy đơn. Đã bỏ `onclick` inline.
- **Header bảo vệ:** `Content-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'`,
  `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`, `Referrer-Policy: no-referrer`.
- **Giới hạn:** web admin vẫn chạy **HTTP thường, chưa có TLS** → Basic Auth chỉ che mật khẩu ở mức
  encoding, không mã hoá đường truyền. Chỉ phù hợp demo trong LAN, không dùng cho môi trường thật.

### 3.14 `StatsServiceImpl` — RMI

```java
public StatsServiceImpl(ServerContext ctx) throws RemoteException {
    super(NetConfig.RMI_OBJECT_PORT);        // export ở cổng cố định 1100
}
public static void start(ServerContext ctx) throws Exception {
    System.setProperty("java.rmi.server.hostname", NetConfig.firstIpv4());
    LocateRegistry.createRegistry(1099);     // "danh bạ" tên → object
    Naming.rebind("rmi://127.0.0.1:1099/StatsService", new StatsServiceImpl(ctx));
}
```

- Phải `super(port)` vì nếu để mặc định, RMI chọn cổng **ngẫu nhiên** → firewall chặn, máy khác không gọi được.
- `java.rmi.server.hostname` = IP LAN: stub gửi kèm địa chỉ này; máy nhiều card mạng hay bị chọn IP 169.254.x → sai.
- Client (`StatsDialog`): `LocateRegistry.getRegistry(host, 1099).lookup("StatsService")` trong `SwingWorker`
  → gọi mạng **không** làm treo giao diện; kết quả trả về được đẩy vào UI ở `done()`.

### 3.15 `MainFrame` — điều hướng màn hình

```java
public void onMessage(Message m) { SwingUtilities.invokeLater(() -> handle(m)); }  // luôn về EDT
private void handle(Message m) {
    switch (m.type) {
        case MessageType.LOGIN_OK -> { nickname = JsonCodec.payload(m, String.class); show(LOBBY); }
        case MessageType.ROOM_UPDATED -> { waitingPanel.update(...); if ("WAITING".equals(state)) show(WAITING); }
        case MessageType.QUESTION -> quizPanel.showQuestion(...);
        ...
    }
}
```

Swing chỉ an toàn khi cập nhật UI từ **EDT** → thread `ServerListener` phải `invokeLater`.

---

## 4. “Bộ câu hỏi ở đâu ra, ai là người ra đề?” — câu hỏi chắc chắn bị hỏi

### 4.1 Sự thật trong code (nắm chắc 4 điểm)

| Nguồn | Vị trí | Vai trò |
|---|---|---|
| Bộ 14 câu mẫu | `sql/quiz_game.sql` (lệnh `INSERT INTO questions ...`) | Dữ liệu khởi tạo, import 1 lần |
| Nguồn chính thức lúc chạy | bảng `questions` trong MySQL | Server đọc mỗi khi bắt đầu trận |
| Người ra đề | **quản trị/giáo viên** qua web `http://localhost:8080/questions` (đăng nhập admin, thêm/sửa/xoá) hoặc INSERT bằng SQL | Thêm câu hỏi **không cần sửa code** |
| Dự phòng | `QuestionService.FALLBACK` (12 câu hard-code) | Chỉ dùng khi DB lỗi/rỗng, có log cảnh báo |

**Điểm mấu chốt để nói với thầy:** câu hỏi là **dữ liệu, không phải code**. Code chỉ là "cái máy bốc đề":
`QuestionDao.findAll()` đọc `WHERE is_active=1` → `QuestionService.pick(10)` trộn và lấy 10 câu → gửi xuống client.

### 4.2 Câu trả lời mẫu (nói 30–40 giây)

> "Thưa thầy, bộ câu hỏi không nằm trong mã nguồn mà là dữ liệu trong bảng `questions` của MySQL.
> Em có sẵn 14 câu mẫu trong file `sql/quiz_game.sql` để import. Người ra đề là người quản trị:
> khi server chạy, thầy vào `http://localhost:8080/questions`, đăng nhập tài khoản admin, rồi thêm, sửa, xoá câu hỏi được ngay,
> hoặc INSERT trực tiếp bằng SQL. Mỗi trận server đọc các câu đang bật, trộn ngẫu nhiên rồi bốc 10 câu,
> nên hai trận không giống nhau. Nếu database lỗi thì hệ thống dùng 12 câu dự phòng để demo không bị chết,
> và ghi log cảnh báo rõ ràng."

### 4.3 Bốn câu hỏi nối tiếp và cách đáp

| Thầy hỏi | Trả lời |
|---|---|
| "Vì sao 14 câu mà mỗi trận 10 câu?" | `NetConfig.QUESTIONS_PER_GAME = 10`, `pick()` trộn 14 rồi lấy 10 → mỗi trận khác nhau; muốn 20 câu/trận chỉ đổi 1 hằng số |
| "Thêm 200 câu thì phải sửa code à?" | Không. Chỉ thêm dòng trong bảng `questions` (hoặc dùng web admin). Code không đổi vì đọc động từ DB |
| "Xoá câu hỏi thì mất lịch sử đáp án?" | Không. `QuestionDao.delete` chỉ `UPDATE questions SET is_active = 0` (xoá mềm) nên `player_answers` vẫn giữ khoá ngoại |
| "Đáp án đúng nằm ở đâu, client có thấy không?" | Cột `correct_option` trong DB, **chỉ server đọc**. Client nhận `QuestionView` (không có đáp án), đến `QUESTION_RESULT` mới biết → không gian lận được |

### 4.4 Nếu thầy yêu cầu thao tác thật

1. Mở `http://localhost:8080/questions` → trình duyệt hiện hộp thoại đăng nhập → nhập `admin` / `admin123`
   (hoặc tài khoản đã đặt bằng `-Dquiz.admin.user` / `-Dquiz.admin.password`).
2. Nhập câu hỏi mới + 4 đáp án + chọn đáp án đúng → **Thêm câu hỏi**.
3. Vào MySQL: `SELECT COUNT(*) FROM questions WHERE is_active=1;` → thấy tăng.
4. Chơi 1 trận → câu mới có thể xuất hiện (do trộn ngẫu nhiên).
5. `http://localhost:8080/history` → xem trận vừa chơi, người thắng, điểm (vẫn cần đăng nhập).

---

## 5. Bộ câu hỏi vấn đáp (28 câu — trả lời ngắn, đúng trọng tâm)

| # | Câu hỏi | Trả lời | File |
|---|---|---|---|
| 1 | Vì sao chọn TCP cho game? | Cần đúng thứ tự, không mất gói (đáp án, điểm). UDP chỉ dùng cho tìm server | `TcpServer` |
| 2 | Server phục vụ nhiều client thế nào? | `accept()` liên tục, mỗi socket 1 thread `ClientHandler` | `TcpServer` |
| 3 | Vì sao không dùng thread pool? | Số client nhỏ, mỗi kết nối là phiên dài; thread riêng dễ hiểu, dễ debug | `TcpServer` |
| 4 | 2 client trả lời cùng lúc có sai điểm? | Không: `synchronized(this)` + 3 lớp kiểm tra trong `submit` | `GameSession` |
| 5 | Chống trả lời 2 lần thế nào? | Cờ `player.answered` + kiểm `questionIndex != index` | `GameSession` |
| 6 | Đếm 15 giây ở đâu? | Server: `ScheduledExecutorService.schedule(endQuestion, 15s)`; client chỉ vẽ | `GameSession` |
| 7 | Vì sao không `Thread.sleep(15s)`? | Chiếm thread, không huỷ được; scheduler cho phép `cancel` khi mọi người trả lời xong | `GameSession` |
| 8 | Giao thức giữa client-server? | JSON 1 dòng `{"type","data"}`, 18 loại message, `readLine()` tách gói | `JsonCodec` |
| 9 | Sao không dùng `ObjectOutputStream`? | Phụ thuộc serialVersionUID, khó debug, khó mở rộng/đa ngôn ngữ | `JsonCodec` |
| 10 | Vì sao `synchronized(out)` khi gửi? | 2 thread cùng ghi 1 socket (handler + timer) → tránh trộn gói | `ClientHandler` |
| 11 | Nếu client gửi JSON rác? | `decode` ném exception → trả `ERROR`, giữ kết nối | `ClientHandler` |
| 12 | Client thoát giữa trận? | `finally` → `close` → `logout` → `onDisconnect`: xoá khỏi phòng, phát `NOTICE`, host tự chuyển | `ClientHandler`, `RoomService` |
| 13 | Chủ phòng thoát thì sao? | Host = `players.get(0)` → người kế tiếp; phòng rỗng thì đóng + `session.stop()` | `Room` |
| 14 | Trùng nickname xử lý sao? | Chuẩn hoá khoảng trắng, so sánh lowercase, `putIfAbsent` nguyên tử | `PlayerService` |
| 15 | Nickname cho phép gì? | 2–16 ký tự, chữ (kể cả có dấu), số, khoảng trắng, `_` | `PlayerService` |
| 16 | CSDL mấy bảng, quan hệ? | 5 bảng: questions, players, games, game_players (nối), player_answers | `sql` |
| 17 | Sao 4 đáp án lưu 4 cột? | Luôn đúng 4 lựa chọn → tránh bảng phụ/JOIN, CRUD đơn giản (phi chuẩn hoá có kiểm soát) | `QuestionDao` |
| 18 | Sao dùng `ON DUPLICATE KEY UPDATE`? | Lần ghi lại cùng `(game_id, player_id, question_index)` (ví dụ timeout sau khi đã có dòng) không ném lỗi; đáp án đến muộn thì `submit()` bỏ luôn, không ghi đè | `GameDao` |
| 19 | DB chết giữa trận? | **Chưa kiểm thử thực tế.** Thiết kế: mọi DAO bọc try/catch + log, điểm tính trong RAM, `QuestionService` có 12 câu dự phòng nên trận có thể tiếp tục; đây là suy luận từ code, không phải kết quả đã chạy | `GameSession`, `QuestionService` |
| 20 | UDP discovery hoạt động sao? | Client gửi `QUIZ_DISCOVER` broadcast + loopback; server trả IP/cổng; timeout 1.5s | `ServerFinder` |
| 21 | Multicast khác broadcast? | Chỉ tới nhóm đăng ký (`joinGroup`), TTL=1 giữ trong LAN | `MulticastNotifier` |
| 22 | HTTP server dựng bằng gì? | `com.sun.net.httpserver` có sẵn trong JDK, không cần Tomcat; có Basic Auth, CSRF token, `/save` `/delete` chỉ POST | `HttpAdminServer` |
| 23 | RMI là gì, khác socket? | Gọi phương thức object ở máy khác như local (stub + marshalling); socket phải tự định nghĩa giao thức | `StatsService` |
| 24 | Vì sao export RMI ở cổng 1100? | Tránh cổng ngẫu nhiên bị firewall chặn khi demo LAN | `StatsServiceImpl` |
| 25 | Làm sao chạy 2 máy? | Mở TCP 5050/8080/1099/1100 + UDP 5051/5052; client nhập IP LAN hoặc bấm tìm server | `README` |
| 26 | `Room.addIfSpace` khác `Room.add` thế nào? | `addIfSpace` kiểm tra sức chứa và thêm trong **cùng một khoá** `synchronized`; `add` thêm vô điều kiện → dùng `addIfSpace` để không vượt 5 người khi join đồng thời | `Room` |
| 27 | Join sai mã / phòng đầy có mất phòng cũ không? | Không. `RoomService.join` kiểm tra mã, trạng thái, sức chứa **trước**; chỉ `detach()` phòng cũ sau khi `addIfSpace()` thành công. Chỉ chặn đổi phòng khi phòng hiện tại đang `PLAYING` | `RoomService` |
| 28 | LOGIN lần hai trên cùng socket thì sao? | Bị từ chối bằng `ERROR "Bạn đã đăng nhập với nickname ..."`, không ghi đè phiên; đóng socket mới giải phóng nickname | `ClientHandler` |

> **Giới hạn cần nói đúng khi vấn đáp:** các kịch bản LAN 2 máy, RMI xuyên máy, multicast xuyên máy và
> tắt MySQL giữa trận **chưa được kiểm chứng thực tế** trong quá trình làm đồ án. Phần đã chạy thật là
> 2 client trên cùng máy, 1 phòng, đủ 10 câu (xem `BAO-CAO.md` mục 5).
> Web admin dùng HTTP thường (chưa TLS); Basic Auth `admin/admin123` chỉ để demo.
> Các lỗi P1/P2 (ghi DB trong `synchronized`, `stop()` chưa gọi ở một số luồng, connect GUI chặn EDT,
> `MulticastListener` tạo thêm mỗi lần connect, countdown client cục bộ) **chưa sửa**; trận cũ **không hồi tố** `player_count`.

---

## 6. Năm bài tập sửa code để hiểu sâu (làm thử 10–15 phút/bài)

| # | Yêu cầu | Sửa ở đâu | Bạn sẽ học được |
|---|---|---|---|
| 1 | Đổi 100 điểm → 200 điểm | `NetConfig.POINTS_PER_CORRECT` | Hằng số dùng chung, không hard-code rải rác |
| 2 | Cho phòng 8 người | `NetConfig.MAX_PLAYERS` (+ kiểm tra UI `WaitingPanel` hiển thị) | Luật chơi tập trung 1 chỗ |
| 3 | Mỗi câu 20 giây | `NetConfig.SECONDS_PER_QUESTION` | Server là nguồn sự thật, client lấy `QuestionView.seconds` |
| 4 | Cộng điểm theo tốc độ (đúng + 100, còn ≤5s +50) | `GameSession.submit` + `QuestionResult`/`ScoreEntry.delta` | Cách tính `answered_ms`, tác động lên UI |
| 5 | Thêm lệnh `CHAT` gửi tin nhắn cho cả phòng | `MessageType` (thêm hằng) + `ClientHandler.switch` + `Room.broadcast` + panel client | Trọn vẹn 1 tính năng xuyên 3 tầng |

> Mẹo trả lời khi bị hỏi câu khó: nói theo 3 lớp **"dữ liệu ở đâu → luật ở đâu → giao diện ở đâu"**.
> Ví dụ "điểm": dữ liệu `Player.score`, luật `GameSession.submit`, hiển thị `QuizPanel.scoreLabel`.

---

## 7. Checklist 20 phút trước khi vào vấn đáp

- [ ] Nhớ 5 cổng: **5050 TCP** (game), **5051 UDP** (tìm server), **5052 multicast** (thông báo), **8080 HTTP** (admin), **1099/1100 RMI** (thống kê).
- [ ] Nhớ 8 lệnh client gửi: `LOGIN, CREATE_ROOM, JOIN_ROOM, LEAVE_ROOM, START_GAME, ANSWER, PLAY_AGAIN, PING`.
- [ ] Nhớ 3 trạng thái phòng: `WAITING → PLAYING → FINISHED`.
- [ ] Nhớ luật: 5 người tối đa, ít nhất 2, 10 câu, 15s, +100 điểm, nghỉ 3,5s xem đáp án.
- [ ] Nhớ 5 bảng DB và bảng nối `game_players`.
- [ ] Thuộc câu "nguồn câu hỏi / ai ra đề" (mục 4).
- [ ] Nhớ web admin giờ **cần đăng nhập** `admin` / `admin123`; `/save` `/delete` chỉ POST và có CSRF token.
- [ ] Nhớ `player_answers.question_id` cho phép `NULL` (câu dự phòng) và `games.player_count` lấy số người lúc kết thúc.
- [ ] Bật MySQL + server trước khi vào; mở sẵn 2 client và tab `localhost:8080` (đăng nhập admin trước khi demo).
