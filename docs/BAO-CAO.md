# BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH MẠNG
## QUIZ ARENA — GAME TRẮC NGHIỆM TRỰC TUYẾN THEO MÔ HÌNH CLIENT–SERVER

| Thông tin | Nội dung |
|---|---|
| Sinh viên thực hiện | …………………………………… |
| MSSV / Lớp | …………………………………… |
| Giảng viên hướng dẫn | …………………………………… |
| Học kỳ / Năm học | …………………………………… |
| Ngôn ngữ – công nghệ | Java 17 (Swing), TCP/UDP Socket, Multicast, HTTP, RMI, JDBC + MySQL |
| Quy mô mã nguồn | 49 tệp `.java` → 53 lớp, 3.235 dòng |
| Thư viện ngoài | Gson 2.10.1 (JSON), MySQL Connector/J 8.4.0 |

---

## MỤC LỤC

1. Giới thiệu
2. Cơ sở lý thuyết
3. Phân tích và thiết kế hệ thống
4. Cài đặt
5. Kiểm thử và đánh giá
6. Kết luận và hướng phát triển
- Tài liệu tham khảo
- Phụ lục A — Hướng dẫn cài đặt và chạy
- Phụ lục B — Kịch bản demo 5 phút
- Phụ lục C — Câu hỏi bảo vệ thường gặp

---

## 1. GIỚI THIỆU

### 1.1 Lý do chọn đề tài

Game trắc nghiệm trực tuyến là bài toán hội tụ gần như đủ các kỹ thuật cốt lõi của môn Lập trình mạng:
kết nối **TCP** nhiều phiên đồng thời, **giao thức ứng dụng tự thiết kế**, **xử lý đa luồng và đồng bộ**,
**lưu trữ quan hệ**, cùng các mô hình mạng bổ trợ (**UDP**, **multicast**, **HTTP**, **RMI**).
Đề tài còn có ưu điểm là **demo trực quan**: hội đồng nhìn thấy ngay 3–5 người chơi cùng vào phòng,
đồng hồ chạy, điểm thay đổi, bảng xếp hạng, web quản trị cập nhật realtime.

### 1.2 Mục tiêu

1. Xây dựng ứng dụng client–server hoàn chỉnh: đăng nhập, tạo/vào phòng, thi đấu 10 câu, xếp hạng, chơi lại.
2. Thiết kế giao thức ứng dụng riêng trên TCP, chạy được trên **localhost**; kiến trúc đặt mục tiêu chạy **LAN nhiều máy** nhưng phần này **chưa được kiểm chứng** trong quá trình làm đồ án.
3. Áp dụng đúng mô hình đa luồng: mỗi client một luồng, tài nguyên dùng chung được đồng bộ.
4. Lưu dữ liệu bền vững bằng MySQL qua JDBC; xử lý lỗi DB không làm sập game.
5. Vận dụng thêm 4 dịch vụ mạng độc lập: UDP discovery, multicast, HTTP admin, RMI thống kê.

### 1.3 Phạm vi

- **Trong phạm vi:** game trắc nghiệm 4 lựa chọn, tối đa 5 người/phòng, nhiều phòng song song; quản trị câu hỏi
  và xem lịch sử qua web; thống kê qua RMI.
- **Ngoài phạm vi:** tài khoản **người chơi** có mật khẩu, chat trong phòng, phục hồi phiên khi mất mạng, thanh toán/quảng cáo.

---

## 2. CƠ SỞ LÝ THUYẾT

### 2.1 Các công nghệ mạng sử dụng

| Công nghệ | Khái niệm cốt lõi | Vai trò trong đồ án | Lớp tiêu biểu |
|---|---|---|---|
| **TCP Socket** | Kết nối hướng luồng, tin cậy, đúng thứ tự, bắt tay 3 bước | Kênh chính của toàn bộ game | `TcpServer`, `ClientHandler`, `GameClient` |
| **Đa luồng** | Nhiều luồng chia sẻ tài nguyên, cần `synchronized`/concurrent | 1 luồng/client + 1 luồng timer/trận | `TcpServer`, `GameSession` |
| **UDP + broadcast** | Không kết nối, không bảo đảm, gói rời rạc | Client tự tìm IP server trong LAN | `UdpDiscoveryService`, `ServerFinder` |
| **Multicast** | Gửi 1 gói tới nhóm đã `joinGroup` | Phát thông báo trận đấu (bắt đầu/kết thúc) | `MulticastNotifier`, `MulticastListener` |
| **HTTP** | Request/response, không trạng thái | Web quản trị câu hỏi + lịch sử trận | `HttpAdminServer` |
| **RMI** | Gọi phương thức từ xa qua stub, tham số phải `Serializable` | Truy vấn thống kê từ máy khác | `StatsService`, `StatsServiceImpl` |
| **JDBC + MySQL** | `Connection` → `PreparedStatement` → `ResultSet` | Lưu câu hỏi, trận, từng đáp án, thống kê | `dao/*` |
| **JSON** | Định dạng văn bản có cấu trúc | Nội dung giao thức ứng dụng | `JsonCodec` |

### 2.2 Vì sao TCP cho phần chơi, UDP cho phần tìm server?

- Đáp án, điểm, thứ tự câu **không được mất và không được sai thứ tự** → TCP.
- Tìm server chỉ là "hỏi–đáp 1 gói", mất thì người dùng bấm lại, và broadcast UDP là cách duy nhất
  để một client chưa biết IP server có thể phát hiện server trong LAN → UDP.

---

## 3. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG

### 3.1 Kiến trúc tổng thể

Hệ thống theo mô hình **client–server mỏng (thin client)**: server giữ toàn bộ trạng thái và luật chơi,
client chỉ hiển thị và gửi lệnh. Nhờ vậy client **không thể gian lận** vì không bao giờ nhận đáp án đúng trước.

```
┌─────────────────────────── MÁY CHỦ (ServerMain + ServerContext) ───────────────────────────┐
│                                                                                            │
│  TcpServer :5050 ──► ClientHandler (1 thread/client) ──► RoomService ──► Room               │
│                              │                                  │          │                │
│                              │                                  │      GameSession           │
│                              ▼                                  ▼      (timer, điểm)         │
│                       PlayerService                      QuestionService                    │
│                              │                                  │                            │
│                              └──────────────► DAO ─────────────► MySQL quiz_game             │
│                                                                                            │
│  UdpDiscoveryService :5051     MulticastNotifier :5052                                      │
│  HttpAdminServer :8080         StatsServiceImpl :1099 (registry) / 1100 (object)            │
└────────────────────────────────────────────────────────────────────────────────────────────┘
      ▲ TCP/JSON              ▲ UDP broadcast          ▲ HTTP                ▲ RMI
┌─────┴──────┐  ┌─────────────┴───┐  ┌────────────────┴────┐  ┌──────────────┴────────┐
│ Client 1   │  │ Client 2…5      │  │ Trình duyệt quản trị│  │ Ứng dụng RMI client   │
│ MainFrame  │  │ MainFrame       │  │ (localhost:8080)    │  │ (StatsDialog)         │
└────────────┘  └─────────────────┘  └─────────────────────┘  └───────────────────────┘
```

*[Hình 3.1 — Chèn ảnh: cửa sổ server đang chạy + 3 cửa sổ client]*

**Nguyên tắc thiết kế quan trọng:** TCP là **lõi**; 4 dịch vụ còn lại được khởi động trong `try/catch` riêng
trong `ServerContext.start()`. Nếu cổng bị chiếm hoặc mạng chặn multicast, server vẫn chạy và game vẫn chơi được.

### 3.2 Tác nhân và chức năng

| Tác nhân | Chức năng |
|---|---|
| **Người chơi** | Đăng nhập nickname; tạo phòng / vào phòng bằng mã; chờ; trả lời 10 câu; xem xếp hạng; chơi lại; rời phòng |
| **Chủ phòng** (người tạo) | Toàn bộ quyền của người chơi + bắt đầu trận + chơi lại |
| **Quản trị** | Đăng nhập web admin bằng HTTP Basic Auth; xem dashboard; thêm/sửa/xoá câu hỏi; xem lịch sử trận |
| **Hệ thống** | Bốc đề, đếm giờ, chấm điểm, lưu DB, phát thông báo multicast |

### 3.3 Thiết kế giao thức ứng dụng

**Định dạng:** mỗi message là **một dòng JSON** kết thúc bằng `\n`, gồm `type` (chuỗi lệnh) và `data` (object).

```json
{"type":"JOIN_ROOM","data":{"code":"AXJ66M"}}
{"type":"QUESTION","data":{"index":3,"total":10,"content":"...","options":["A","B","C","D"],"seconds":15}}
```

| # | Type | Chiều | Trường `data` | Ý nghĩa |
|---|---|---|---|---|
| 1 | `LOGIN` | C→S | `nickname` | Đăng nhập |
| 2 | `CREATE_ROOM` | C→S | — | Tạo phòng mới |
| 3 | `JOIN_ROOM` | C→S | `code` | Vào phòng bằng mã |
| 4 | `LEAVE_ROOM` | C→S | — | Rời phòng |
| 5 | `START_GAME` | C→S | — | Chủ phòng bắt đầu |
| 6 | `ANSWER` | C→S | `index`, `option` | Trả lời câu hiện tại |
| 7 | `PLAY_AGAIN` | C→S | — | Chủ phòng đưa phòng về WAITING |
| 8 | `PING` | C→S | — | Kiểm tra kết nối |
| 9 | `LOGIN_OK` | S→C | chuỗi nickname đã chuẩn hoá | Đăng nhập thành công |
| 10 | `ROOM_UPDATED` | S→C | `RoomState` | Ảnh chụp phòng (mã, host, state, danh sách) |
| 11 | `GAME_STARTING` | S→C | `GameStart(total, seconds)` | Trận bắt đầu |
| 12 | `QUESTION` | S→C | `QuestionView` | Câu hỏi hiện tại |
| 13 | `ANSWER_ACCEPTED` | S→C | chuỗi `A/B/C/D` | Server đã ghi nhận đáp án |
| 14 | `QUESTION_RESULT` | S→C | `QuestionResult` | Đáp án đúng + điểm hiện tại |
| 15 | `GAME_OVER` | S→C | `GameResult` | Xếp hạng cuối trận |
| 16 | `PONG` | S→C | — | Phản hồi ping |
| 17 | `NOTICE` | S→C | `Notice` | Thông báo (người chơi rời phòng…) |
| 18 | `ERROR` | S→C | `Notice` | Lỗi nghiệp vụ (trùng tên, phòng đầy…) |

**Vì sao JSON theo dòng thay vì `ObjectOutputStream`?**

| Tiêu chí | JSON 1 dòng | ObjectOutputStream |
|---|---|---|
| Tách gói | `readLine()` là xong | Phải tự quản lý khung dữ liệu |
| Debug | Đọc được bằng mắt/telnet | Dạng nhị phân |
| Tương thích | Đa ngôn ngữ | Chỉ Java, phụ thuộc `serialVersionUID` |
| Mở rộng | Thêm trường không phá client cũ | Thay đổi lớp dễ vỡ |

### 3.4 Thiết kế đa luồng và đồng bộ

| Thành phần | Cơ chế | Lý do |
|---|---|---|
| Vòng `accept` | Thread `tcp-accept` (daemon) | `accept()` chặn, không được chiếm EDT của Swing |
| Mỗi client | Thread `client-N` chạy `ClientHandler` | Client này chờ không ảnh hưởng client khác |
| Ghi socket | `synchronized (out)` trong `send()` | 2 nguồn ghi: handler và timer của `GameSession` |
| Phòng | `synchronized` cho `add/remove/host/snapshot/state` | Nhiều thread cùng đọc/ghi danh sách người |
| Vào/đổi phòng | `RoomService.join` kiểm tra trước + `Room.addIfSpace` nguyên tử | Không vượt 5 người khi join đồng thời; join lỗi không mất phòng cũ |
| Câu hỏi | `synchronized (this)` + cờ `accepting` | Chặn đáp án đến muộn/trùng |
| Danh sách online/phòng | `ConcurrentHashMap` | Truy cập đồng thời không cần khoá toàn cục |
| Đếm giờ | `ScheduledExecutorService` (1 luồng/trận) | Huỷ được khi mọi người trả lời xong; không chiếm thread |
| Giao diện | `SwingUtilities.invokeLater` | Swing chỉ an toàn trên EDT |

### 3.5 Thiết kế cơ sở dữ liệu

```
questions(id, content, option_a..option_d, correct_option, topic, is_active, created_at)
players(id, nickname UNIQUE, created_at)
games(id, room_code, total_questions, player_count, started_at, ended_at)
game_players(game_id, player_id, total_score, final_rank)        PK(game_id, player_id)
player_answers(id, game_id, player_id, question_id NULL, question_index,
               chosen_option, is_correct, answered_ms)           UNIQUE(game_id, player_id, question_index)
```

| Bảng | Vai trò | Ghi chú thiết kế |
|---|---|---|
| `questions` | Ngân hàng câu hỏi | `is_active` để **xoá mềm**, không mất lịch sử đáp án |
| `players` | Người chơi | `nickname UNIQUE` + `upsert` để đăng nhập lại không tạo trùng |
| `games` | 1 trận | `room_code`, số câu, số người, thời gian bắt đầu/kết thúc; `player_count` được cập nhật lại lúc kết thúc theo số người thực tế còn lại |
| `game_players` | Kết quả từng người trong trận | Bảng nối `games ↔ players`, có `final_rank` |
| `player_answers` | Chi tiết từng câu | `chosen_option` NULL = hết giờ; `question_id` NULL = câu hỏi dự phòng (không có trong bảng `questions`); `answered_ms` để phân tích tốc độ |

**Quyết định thiết kế:** 4 đáp án lưu thành 4 cột thay vì bảng `options` riêng, vì mỗi câu **luôn đúng 4 lựa chọn**
→ giảm JOIN, CRUD đơn giản (phi chuẩn hoá có kiểm soát).

### 3.6 Thiết kế giao diện (9 màn hình)

| # | Màn hình | Lớp | Nội dung chính |
|---|---|---|---|
| 1 | Trang chủ | `HomePanel` | Tên game, Bắt đầu / Xếp hạng / Hướng dẫn |
| 2 | Kết nối | `ConnectPanel` | Nickname, IP, cổng, nút tìm server LAN |
| 3 | Sảnh | `LobbyPanel` | Tạo phòng, nhập mã 6 ký tự |
| 4 | Phòng chờ | `WaitingPanel` | Mã phòng, danh sách người, nút bắt đầu (chỉ host) |
| 5 | Thi đấu | `QuizPanel` | Câu hỏi, 4 đáp án, thanh thời gian, điểm |
| 6 | Kết quả | `ResultPanel` | Bảng xếp hạng trận, chơi lại / rời phòng |
| 7 | Bảng xếp hạng tổng | `StatsDialog` | Số trận, điểm cao nhất, top 10 (qua RMI) |
| 8 | Hướng dẫn | `JOptionPane` | 5 bước chơi |
| 9 | Quản trị web | `HttpAdminServer` | Dashboard, CRUD câu hỏi, lịch sử trận |

*[Hình 3.2 — Chèn ảnh: màn hình phòng chờ]*
*[Hình 3.3 — Chèn ảnh: màn hình thi đấu có thanh thời gian]*

### 3.7 Trạng thái phòng và luật chơi

```
WAITING ──START_GAME (host, ≥2 người)──► PLAYING ──hết 10 câu──► FINISHED ──PLAY_AGAIN (host)──► WAITING
```

- Phòng 6 ký tự (bỏ `I, O, 0, 1` để tránh nhầm), tối đa **5** người, tối thiểu **2** người.
- Vào/đổi phòng bằng `JOIN_ROOM`: kiểm tra mã tồn tại, phòng đích `WAITING`, còn chỗ (nguyên tử qua `addIfSpace`), và phòng hiện tại không `PLAYING`; chỉ rời phòng cũ **sau khi** vào được phòng mới → join lỗi không mất phòng cũ. Riêng `CREATE_ROOM` vẫn giữ hành vi cũ: rời phòng hiện tại trước khi tạo phòng mới.
- Mỗi trận **10 câu** ngẫu nhiên trong ngân hàng, mỗi câu **15 giây**, đúng **+100 điểm**, không đổi đáp án.
- Trả lời xong hoặc hết giờ → công bố đáp án, nghỉ **3,5 giây**, sang câu kế.
- Tất cả cùng trả lời → kết thúc câu **ngay**, không chờ hết 15 giây.

### 3.8 Sơ đồ tuần tự — một câu hỏi

```
Client A            Server (ClientHandler)        GameSession              MySQL
   │  ANSWER{1,C}  ─────────►│                          │                     │
   │                         │ RoomService.answer ─────►│                     │
   │                         │                          │ synchronized(this) │
   │                         │                          │ kiểm accepting/câu/answered
   │                         │                          │ đúng? score += 100  │
   │ ◄── ANSWER_ACCEPTED ────│ ◄────────────────────────│ saveAnswer ────────►│ INSERT
   │                         │                          │ tất cả đã trả lời?  │
   │ ◄── QUESTION_RESULT ────│ ◄── broadcast ───────────│ (đáp án + điểm)     │
   │                         │                          │ schedule 3,5s       │
   │ ◄── QUESTION (câu 2) ───│ ◄── broadcast ───────────│ nextQuestion        │
```

---

## 4. CÀI ĐẶT

### 4.1 Bản đồ module → lớp → kỹ thuật

| Module | Lớp chính | Kỹ thuật nổi bật |
|---|---|---|
| Giao thức dùng chung | `Message`, `MessageType`, `JsonCodec`, `NetConfig`, `dto/*` | Gson, hằng số tập trung |
| Kết nối TCP | `TcpServer`, `ClientHandler` | `ServerSocket`, thread/client, `switch` lệnh |
| Luật chơi | `Room`, `GameSession`, `Player`, `Question` | `ScheduledExecutorService`, đồng bộ, máy trạng thái |
| Nghiệp vụ | `PlayerService`, `RoomService`, `QuestionService` | `ConcurrentHashMap`, regex Unicode, shuffle |
| Lưu trữ | `Database`, `QuestionDao`, `PlayerDao`, `GameDao` | JDBC, `PreparedStatement`, `ON DUPLICATE KEY UPDATE`, batch |
| UDP | `UdpDiscoveryService`, `ServerFinder` | `DatagramSocket`, broadcast + loopback, `setSoTimeout` |
| Multicast | `MulticastNotifier`, `MulticastListener` | `joinGroup`, TTL=1 |
| HTTP | `HttpAdminServer` | `com.sun.net.httpserver`, thread pool, Basic Auth + CSRF + POST-only, escape HTML |
| RMI | `StatsService`, `StatsServiceImpl`, `StatsDialog` | `UnicastRemoteObject(port)`, registry, `SwingWorker` |
| Giao diện | `MainFrame` + 6 panel + `StatsDialog` + `theme/*` | `CardLayout`, custom `paintComponent` |

### 4.2 Ba đoạn code tiêu biểu

**(1) Chấm điểm an toàn đa luồng — `GameSession.submit`**

```java
synchronized (this) {
    if (!accepting || questionIndex != index || player.answered) return;
    if (!"ABCD".contains(option)) return;
    player.answered = true;
    player.chosen = option;
    if (option.equals(current.correctLetter())) {
        player.score += NetConfig.POINTS_PER_CORRECT;
        player.lastDelta = NetConfig.POINTS_PER_CORRECT;
    }
    player.send(MessageType.ANSWER_ACCEPTED, option);
    saveAnswer(player);
    if (allAnswered()) endQuestion();
}
```

**(2) Ghi DB an toàn — `GameDao.saveAnswer` / `endGame`**

```java
// Câu hỏi dự phòng (id <= 0) -> ghi NULL, không vi phạm khoá ngoại, không mất đáp án
if (questionId <= 0) {
    ps.setNull(3, Types.INTEGER);
} else {
    ps.setInt(3, questionId);
}

// Kết thúc trận: cập nhật player_count theo số người thực tế còn lại
"UPDATE games SET ended_at = NOW(), player_count = ? WHERE id = ?"
```

`saveAnswer` còn dùng `ON DUPLICATE KEY UPDATE chosen_option=VALUES(chosen_option), is_correct=VALUES(is_correct), answered_ms=VALUES(answered_ms)`
để lần ghi trùng khoá `(game_id, player_id, question_index)` không ném lỗi. Đáp án đến **sau** khi câu đã đóng
(`accepting=false`) bị `GameSession.submit` bỏ qua, không được ghi nhận.

**(3) Export RMI ở cổng cố định — `StatsServiceImpl`**

```java
super(NetConfig.RMI_OBJECT_PORT);                                  // 1100
System.setProperty("java.rmi.server.hostname", NetConfig.firstIpv4());
LocateRegistry.createRegistry(NetConfig.RMI_PORT);                 // 1099
Naming.rebind("rmi://127.0.0.1:1099/StatsService", new StatsServiceImpl(ctx));
```

### 4.3 Cấu hình tập trung

`NetConfig` giữ toàn bộ tham số: cổng (5050/5051/5052/8080/1099/1100), `MAX_PLAYERS=5`, `MIN_PLAYERS=2`,
`QUESTIONS_PER_GAME=10`, `SECONDS_PER_QUESTION=15`, `POINTS_PER_CORRECT=100`, `REVEAL_DELAY_MS=3500`,
cờ `ENABLE_UDP/HTTP/MULTICAST/RMI`, tài khoản web admin `ADMIN_USER`/`ADMIN_PASSWORD` (mặc định `admin`/`admin123`,
đổi bằng `-Dquiz.admin.user` / `-Dquiz.admin.password`). Đổi luật chơi chỉ sửa một file.

---

## 5. KIỂM THỬ VÀ ĐÁNH GIÁ

### 5.1 Phương pháp

- **Kiểm thử tích hợp tự động** (`test/TestGame.java`, chạy bằng `run-test.bat`): dựng server thật,
  **2 client TCP trên cùng máy, 1 phòng**, chơi hết 10 câu, sau đó kiểm tra UDP/HTTP/RMI và truy vấn lại MySQL.
  Đã chạy thật, `run-test.bat` exit 0.
- **Kiểm thử hồi quy lỗi P0** (`P0Check.java`, harness ngoài project): chạy trên server thật ở 2 chế độ
  `before` / `after`; `before` tái hiện đủ 5 lỗi, `after` đạt 23/23 PASS.
- **Kiểm thử giao diện thủ công**: 1 server + **2 client** trên cùng máy; kiểm tra cửa sổ mở đúng,
  đăng nhập, tạo/vào phòng và chơi.
- **Kiểm thử HTTP thủ công** bằng `curl`: không auth → 401, sai mật khẩu → 401, đúng → 200,
  `/history` → 200; kiểm tra header `Content-Security-Policy` và `X-Frame-Options`.
- **Chưa thực hiện:** tắt MySQL giữa trận, chạy LAN 2 máy, RMI xuyên máy, multicast xuyên máy.
  Các phần này **không được ghi nhận là đã kiểm thử**.

### 5.2 Kết quả

| Mã | Test case | Kỳ vọng | Kết quả |
|---|---|---|---|
| TC01 | Biên dịch toàn bộ | 0 lỗi | **Pass** (exit 0, 53 class) |
| TC02 | Đăng nhập hợp lệ | `LOGIN_OK` | **Pass** |
| TC03 | Đăng nhập trùng tên/khác hoa thường | `ERROR` | **Pass** |
| TC04 | Nickname 1 ký tự / có ký tự lạ | `ERROR` | **Pass** |
| TC05 | Tạo phòng | `ROOM_UPDATED` mã 6 ký tự | **Pass** |
| TC06 | Vào phòng bằng mã sai | `ERROR` "không tồn tại" | **Pass** |
| TC07 | Bắt đầu khi chỉ 1 người | `ERROR` "cần ít nhất 2" | **Pass** |
| TC08 | Người không phải host bấm bắt đầu | `ERROR` | **Pass** |
| TC09 | Chơi đủ 10 câu | `QUESTION` 1→10 | **Pass** |
| TC10 | Trả lời đúng | +100 điểm, `ANSWER_ACCEPTED` | **Pass** |
| TC11 | Trả lời 2 lần cùng câu | Lần 2 bị bỏ qua | **Pass** |
| TC12 | Hết 15 giây | `QUESTION_RESULT` `allAnswered=false` | **Pass** |
| TC13 | Kết thúc trận | `GAME_OVER` xếp hạng giảm dần | **Pass** |
| TC14 | Chơi lại | Phòng về `WAITING`, điểm = 0 | **Pass** |
| TC15 | Lưu DB | `games`, `game_players`, `player_answers` đủ dòng | **Pass** |
| TC16 | UDP discovery | Client nhận đúng IP + cổng | **Pass** |
| TC17 | HTTP admin | Không auth → **401**; Basic Auth đúng → **200**; `/save` `/delete` chỉ POST | **Pass** |
| TC18 | RMI | `totalGames`, `bestScore`, `topPlayers` đúng | **Pass** |
| TC19 | Tắt MySQL giữa trận | Game vẫn chạy, chỉ log cảnh báo | **Chưa kiểm thử** — chỉ suy luận từ `try/catch`, không có bằng chứng chạy thật |
| TC20 | Chạy **2 client** cùng máy | 1 phòng chơi độc lập | **Pass** |

> TC19 **không** phải kết quả Pass. Kịch bản tắt MySQL khi trận đang chạy chưa được thực hiện;
> TC20 cũng chỉ kiểm thử **2 client / 1 phòng**, không phải 3 client / 3 phòng.

**Hồi quy 5 lỗi P0 (harness `P0Check.java`, chạy trên server thật):**

| # | Hành vi trước khi sửa | Sau khi sửa |
|---|---|---|
| 1 | Join mã sai bị đá khỏi phòng cũ | Báo lỗi, **giữ nguyên phòng cũ**; join hợp lệ vẫn đổi được |
| 2 | LOGIN lần 2 trên cùng socket ghi đè phiên | Trả `ERROR`, giữ phiên; đóng socket mới giải phóng nickname |
| 3 | `GET /` không auth → 200; XSS qua nháy đơn; `GET /delete` xoá được | Không auth → 401; escape `'`; `/delete` bằng GET → 405 |
| 4 | Câu dự phòng `id=0` làm mất toàn bộ `player_answers` của trận | Ghi `question_id=NULL`, đáp án vẫn được lưu |
| 5 | `player_count` giữ số người lúc bắt đầu | Cập nhật theo số người **thực tế lúc kết thúc** |

**Về lỗ hổng XSS cũ:** trước bản sửa, `esc()` chỉ thay `& < > "` trong khi nhiều attribute HTML được dựng
bằng **nháy đơn**. Nội dung câu hỏi chứa `'` có thể thoát khỏi attribute và chèn thêm thuộc tính sự kiện
(đã tái hiện bằng chuỗi `P0XSS... onfocus=...`). Bản sửa escape thêm `'` → `&#39;`, bỏ `onclick` inline,
đổi nút xoá sang form POST và thêm CSP `default-src 'none'` + `X-Frame-Options: DENY`.
Đây là mức bảo vệ phù hợp đồ án; web vẫn chạy HTTP thường, chưa có TLS.

**Minh chứng thực tế (log chạy ngày 14/12/2026):**

```
phong AXJ66M | state=WAITING | 2 nguoi | chu phong=Auto1
Cau 1/10: Trong JDBC, đối tượng nào đại diện cho một kết nối... -> chon C (dung: C)
...
Cau 10/10: Cổng mặc định của dịch vụ DNS là? -> chon A (dung: A)
=== XEP HANG CUOI TRAN ===
  1. Auto1  1000 diem
  2. Auto2   500 diem
```

| id | room_code | player_count | ended_at | ghi chú |
|---|---|---|---|---|
| 1 | TAGSNP | 2 | 00:08:56 | trận test đầu tiên |
| 2 | CRJHVW | 2 | 00:17:53 | sau khi import lại DB |
| 4 | AXJ66M | 2 | 01:38:27 | trận demo trước hội đồng |
| 5 | TV2MBR | 3 | 02:07:40 | trận 3 người (anhly / anhnhi / anhmy) |

`player_answers` = **90 dòng** (20 + 20 + 20 + 30 theo 4 trận); cổng mở khi chạy: **5050, 8080, 1099, 1100** (TCP) và **5051, 5052** (UDP).

> Các trận 1/2/4/5 đã ghi trước bản sửa P0 nên `player_count` trong bảng là **số liệu lịch sử**;
> không cập nhật hồi tố. Từ bản sửa này, trận mới mới ghi `player_count` theo số người lúc kết thúc.

### 5.3 Đánh giá

**Ưu điểm**

1. Kiến trúc rõ ràng 3 tầng gói (`common` – `server` – `client`), dễ đọc, dễ mở rộng.
2. Server là nguồn sự thật duy nhất → chống gian lận; client mỏng.
3. Đa luồng đúng chỗ: thread/client, timer/trận, đồng bộ có chủ đích.
4. 4 dịch vụ mạng độc lập, lỗi không lan sang luồng chính.
5. Có cơ chế dự phòng khi DB lỗi/rỗng (12 câu hard-code + `try/catch`), dù **chưa kiểm thử** tắt DB giữa trận.
6. Chỉ 2 thư viện ngoài, không framework nặng.

**Hạn chế**

1. **Người chơi** không có mật khẩu; TCP và HTTP đều chưa mã hoá bằng TLS.
2. Không hỗ trợ kết nối lại giữa trận.
3. Điểm cố định +100, chưa thưởng theo tốc độ.
4. Web admin đã có **Basic Auth + CSRF + POST-only**, nhưng vẫn chạy **HTTP thường (chưa TLS)**;
   tài khoản mặc định `admin/admin123` chỉ dành cho demo (đổi bằng system properties).
5. **Chưa kiểm chứng:** LAN 2 máy, RMI xuyên máy, multicast xuyên máy.
6. **Chưa kiểm chứng:** tắt MySQL giữa trận; chỉ suy luận từ `try/catch` và bộ câu hỏi dự phòng.
7. Các trận cũ không được cập nhật hồi tố `player_count`.
8. Các lỗi P1/P2 chưa thuộc phạm vi sửa lần này: ghi DB trong `synchronized(this)` của `GameSession`,
   `stop()` không được gọi ở một số luồng, kết nối GUI chặn EDT, tạo thêm `MulticastListener` mỗi lần connect,
   countdown phía client là cục bộ; `CREATE_ROOM` vẫn cho phép rời phòng đang `PLAYING`.
9. Multicast/RMI phụ thuộc cấu hình mạng của phòng thi.

---

## 6. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 6.1 Kết quả đạt được

- Hoàn thành ứng dụng client–server chạy ổn định trên **một máy**; kiến trúc thiết kế cho LAN nhiều máy
  nhưng **chưa kiểm chứng** chạy 2 máy thực tế.
- Giao thức riêng 18 message trên TCP, đa luồng, đồng bộ đúng.
- Lưu trữ đầy đủ 5 bảng MySQL: ngân hàng câu hỏi, người chơi, trận, kết quả, chi tiết đáp án.
- Tích hợp 4 dịch vụ mạng bổ trợ (UDP, multicast, HTTP, RMI) hoạt động độc lập.
- Có web quản trị (Basic Auth + CSRF) và bộ kiểm thử tự động.
- Đã kiểm toán và sửa **5 lỗi P0**, có harness tái hiện trước/sau (`P0Check.java`) và chạy hồi quy `run-test.bat`.

### 6.2 Hướng phát triển

1. Tài khoản người chơi có mật khẩu (BCrypt) + TLS cho cả TCP và HTTP.
2. Chat trong phòng, avatar, câu hỏi theo chủ đề/độ khó.
3. Cộng điểm theo tốc độ, streak bonus.
4. Phục hồi phiên (reconnect), chế độ khán giả.
5. Đóng gói `jpackage` thành file cài đặt; xuất báo cáo PDF từ web admin.
6. Hỗ trợ hàng trăm client: thread pool + NIO hoặc message queue.
7. Kiểm thử thực tế LAN 2 máy, RMI/multicast xuyên máy và tắt MySQL giữa trận.

---

## TÀI LIỆU THAM KHẢO

1. Oracle, *Java SE 17 API Specification* — `java.net`, `java.rmi`, `java.util.concurrent`.
2. Oracle, *JDBC API Tutorial and Reference*; MySQL, *Connector/J 8.4 Developer Guide*.
3. Google, *Gson 2.10 User Guide*.
4. Slide bài giảng **Lập trình mạng** — TCP/UDP, Multicast, RMI, HTTP.
5. Javadoc `com.sun.net.httpserver` (JDK 17).

---

## PHỤ LỤC A — HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY

```bat
start-mysql.bat     :: bật MySQL (hoặc XAMPP Control Panel -> Start MySQL)
import-db.bat       :: tạo database quiz_game + 5 bảng + 14 câu hỏi (xoá DB cũ)
build.bat           :: biên dịch ra bin\
run-server.bat      :: chạy server (GUI + TCP 5050 + HTTP 8080 + RMI 1099/1100)
run-client.bat      :: mở 1 client
run-demo-clients.bat:: mở 3 client (An / Binh / Chi)
run-test.bat        :: chạy bộ kiểm thử tự động
```

- Mở bằng Eclipse: `File → Import → Existing Projects into Workspace` → chọn thư mục project.
- Cấu hình DB ở `src/quizgame/server/dao/Database.java` (mặc định `root`, mật khẩu rỗng).
- Đổi cổng/luật chơi ở `src/quizgame/common/NetConfig.java`.
- **Nâng cấp DB cũ:** chạy một lần `mysql -u root quiz_game < sql\migrate-p0.sql` trước khi dùng bản mới
  (cho phép `player_answers.question_id = NULL`). Cài mới bằng `import-db.bat` thì không cần bước này.
- **Web admin:** mở `http://localhost:8080`, đăng nhập `admin` / `admin123`
  (đổi bằng `-Dquiz.admin.user=... -Dquiz.admin.password=...` khi chạy server).

---

## PHỤ LỤC B — KỊCH BẢN DEMO 5 PHÚT

1. **0:00** Bật MySQL + server → chỉ vào log: MySQL OK, TCP 5050, UDP 5051, Multicast 5052, HTTP 8080, RMI 1099.
2. **0:30** Mở 3 client → đăng nhập `An`, `Binh`, `Chi` → chứng minh chặn trùng tên (thử `An` lần 2).
3. **1:00** `An` tạo phòng → đọc mã → 2 người vào bằng mã → màn phòng chờ tự cập nhật (TCP broadcast).
4. **1:30** Host bấm bắt đầu → chơi 2–3 câu: chỉ ra thanh 15 giây, +100 điểm, không đổi được đáp án.
5. **2:30** Mở `http://localhost:8080` → đăng nhập `admin` / `admin123` → dashboard → thêm 1 câu hỏi mới → `/history`.
6. **3:30** Bấm **BẢNG XẾP HẠNG TỔNG (RMI)** → số trận/điểm cao nhất/top.
7. **4:00** Bấm **TÌM SERVER TRONG MẠNG LAN** → chứng minh UDP discovery.
8. **4:30** Kết thúc trận → bảng xếp hạng → **CHƠI LẠI** → phòng về WAITING.

---

## PHỤ LỤC C — CÂU HỎI BẢO VỆ THƯỜNG GẶP

Xem đầy đủ **28 câu + trả lời** trong `docs/GIAI-THICH-CODE.md` (mục 5). Tóm tắt 10 câu chính:

| Câu hỏi | Trả lời ngắn |
|---|---|
| Vì sao TCP cho game? | Cần đúng thứ tự, không mất gói |
| Server đa client thế nào? | Mỗi socket 1 thread `ClientHandler` |
| 2 người trả lời cùng lúc? | `synchronized(this)` + 3 lớp kiểm tra |
| Chống trả lời 2 lần? | Cờ `answered` + so `index` |
| Đếm giờ ở đâu? | Server dùng `ScheduledExecutorService` |
| Giao thức là gì? | JSON 1 dòng, 18 loại message |
| Câu hỏi ở đâu ra? | Bảng `questions` trong MySQL, admin tạo qua web |
| Đáp án đúng client có biết? | Không, chỉ server giữ |
| RMI khác socket? | Gọi method từ xa qua stub, cần `Serializable` |
| DB chết thì sao? | Try/catch + log, game vẫn chạy theo thiết kế; **chưa kiểm thử tắt DB giữa trận** |
