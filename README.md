# QUIZ ARENA — Game trắc nghiệm trực tuyến (Java Client–Server)

Đồ án môn **Lập trình mạng**. Hệ thống gồm **1 máy chủ** và **nhiều máy khách** chơi game trắc nghiệm theo phòng,
giao tiếp chính bằng **TCP socket đa luồng**, dữ liệu lưu trong **MySQL qua JDBC**.
Ngoài phần lõi, đồ án cài đặt thêm 4 dịch vụ mạng: **UDP discovery**, **Multicast thông báo**, **HTTP admin**, **RMI thống kê**.

- Ngôn ngữ: Java 17 (Swing cho giao diện), JDBC, Gson
- Quy mô: **49 tệp `.java` trong `src/` → 53 lớp** (49 lớp top-level + 4 nested/anonymous; chưa tính `test/TestGame.java`). Chạy `build.bat` để tạo `bin/`.
- Thư viện ngoài: `gson-2.10.1.jar`, `mysql-connector-j-8.4.0.jar` (đã kèm trong `lib/`)
- Không dùng Spring / Node / React; HTTP dùng `com.sun.net.httpserver` có sẵn trong JDK

---

## 1. Yêu cầu môi trường

| Thành phần | Yêu cầu |
|---|---|
| JDK | 17 trở lên. Các script tự dò JDK qua `env.bat` (theo thứ tự: `.\jdk17`, `JAVA_HOME`, `Documents\jdk17\jdk-*`, `Program Files`, rồi `PATH`) |
| CSDL | MySQL 8 / MariaDB 10.4 (XAMPP có sẵn) |
| Hệ điều hành | Windows / Linux / macOS đều được (script `.bat` dành cho Windows) |
| Mạng | 1 máy (localhost) đã kiểm thử; nhiều máy cùng LAN theo thiết kế, **chưa kiểm chứng** |

Kiểm tra nhanh:

```bat
java -version
javac -version
```

Nếu máy chưa có JDK trong `PATH`, chỉ cần chép thư mục JDK vào `QuizGameOnline\jdk17` (tức có `jdk17\bin\javac.exe`)
hoặc đặt biến môi trường `JAVA_HOME` — mọi script sẽ tự dùng.

---

## 2. Cài đặt và chạy trong 4 bước

```bat
:: 1) Bật MySQL (hoặc mở XAMPP Control Panel -> Start "MySQL")
start-mysql.bat

:: 2) Tạo database quiz_game + 5 bảng + 14 câu hỏi mẫu  (CẢNH BÁO: xoá DB cũ)
import-db.bat

:: 3) Biên dịch
build.bat

:: 4) Chạy server, sau đó mở client
run-server.bat
run-client.bat
:: hoặc mở sẵn 3 client để demo:
run-demo-clients.bat
```

Cách build/run thủ công (dùng đường dẫn JDK trên máy bạn):

```bat
dir /s /b src\*.java > sources.txt
"%JAVA_HOME%\bin\javac.exe" -encoding UTF-8 -d bin -cp "lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" @sources.txt
"%JAVA_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -cp "bin;lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" quizgame.server.ServerMain
"%JAVA_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -cp "bin;lib\gson-2.10.1.jar;lib\mysql-connector-j-8.4.0.jar" quizgame.client.ClientMain
```

### Mở bằng Eclipse

1. `File → Import… → General → Existing Projects into Workspace`
2. `Select root directory` = thư mục `QuizGameOnline` (đã có `.project`, `.classpath`, `.settings/`)
3. Nếu Eclipse báo sai JRE: `Project → Properties → Java Build Path → Libraries` chọn JDK 17
4. Chạy: `ServerMain.java` → `Run As → Java Application`, tương tự `ClientMain.java`

---

## 3. Cấu hình

| File | Nội dung cần sửa khi đổi máy |
|---|---|
| `src/quizgame/server/dao/Database.java` | `URL`, `USER`, `PASSWORD` của MySQL |
| `src/quizgame/common/NetConfig.java` | Cổng TCP/UDP/Multicast/HTTP/RMI, số người tối đa, số câu, thời gian mỗi câu, cờ `ENABLE_UDP/HTTP/MULTICAST/RMI` |
| `start-mysql.bat`, `import-db.bat` | Biến `MYSQL_BIN` (đường dẫn XAMPP) |

Mặc định kết nối: `jdbc:mysql://localhost:3306/quiz_game`, user `root`, mật khẩu rỗng.

---

## 4. Cổng và giao thức sử dụng

| Cổng | Giao thức | Lớp phụ trách | Chức năng |
|---|---|---|---|
| 5050 | TCP | `TcpServer`, `ClientHandler` | Toàn bộ luồng game (đăng nhập, phòng, câu hỏi, đáp án, kết quả) |
| 5051 | UDP | `UdpDiscoveryService`, `ServerFinder` | Client broadcast `QUIZ_DISCOVER` để tự tìm IP server trong LAN |
| 5052 | Multicast (230.0.0.1) | `MulticastNotifier`, `MulticastListener` | Server phát thông báo trận đấu cho cả mạng |
| 8080 | HTTP | `HttpAdminServer` | Web quản trị: dashboard, CRUD câu hỏi, lịch sử trận |
| 1099 | RMI registry | `StatsServiceImpl` | Đăng ký dịch vụ thống kê |
| 1100 | RMI | `StatsService` | Tổng số trận, điểm cao nhất, top người chơi |

**Nguyên tắc thiết kế:** TCP là lõi, chạy độc lập. Bốn dịch vụ còn lại bọc trong `try/catch` — nếu cổng bị chiếm hoặc
mạng chặn multicast thì server vẫn khởi động và game vẫn chơi bình thường (chỉ ghi log cảnh báo).

---

## 5. Cấu trúc mã nguồn

```
QuizGameOnline/
├─ src/quizgame/
│  ├─ common/            NetConfig, Message, MessageType, JsonCodec
│  ├─ common/dto/        PlayerInfo, RoomState, QuestionView, QuestionResult,
│  │                     ScoreEntry, GameResult, GameStart, Notice, PlayerStat
│  ├─ rmi/               StatsService (interface)
│  ├─ server/
│  │  ├─ ServerMain, ServerContext        (khởi động + nối các service)
│  │  ├─ net/            TcpServer, ClientHandler, UdpDiscoveryService, MulticastNotifier
│  │  ├─ game/           Room, Player, Question, GameSession  (luật chơi + chấm điểm)
│  │  ├─ service/        PlayerService, RoomService, QuestionService, StatsServiceImpl
│  │  ├─ dao/            Database, QuestionDao, PlayerDao, GameDao
│  │  ├─ web/            HttpAdminServer
│  │  └─ ui/             ServerFrame
│  └─ client/
│     ├─ ClientMain, GameClient, ServerListener, ServerFinder, MulticastListener
│     └─ ui/             MainFrame, HomePanel, ConnectPanel, LobbyPanel, WaitingPanel,
│                        QuizPanel, ResultPanel, StatsDialog, theme/
├─ lib/                  gson-2.10.1.jar, mysql-connector-j-8.4.0.jar
├─ sql/quiz_game.sql     Schema + 14 câu hỏi mẫu
├─ docs/BAO-CAO.md       Khung báo cáo + bộ câu hỏi bảo vệ
├─ bin/                  Class files do build.bat tạo ra (không commit)
├─ test/TestGame.java    Kịch bản kiểm thử tự động (2 client TCP + UDP + HTTP + RMI; ghi DB qua luồng game)
├─ docs/GIAI-THICH-CODE.md  Tài liệu học code + 28 câu vấn đáp
└─ *.bat                 env (dò JDK) / build / run-server / run-client / run-demo-clients
                         / run-test / start-mysql / import-db
```

---

## 6. Giao thức ứng dụng

Mỗi message là **1 dòng JSON** kết thúc bằng `\n`:

```json
{"type":"ANSWER","data":{"index":1,"option":"B"}}
```

| Chiều | Type | Ý nghĩa |
|---|---|---|
| C→S | `LOGIN` | Đăng nhập bằng nickname |
| C→S | `CREATE_ROOM` / `JOIN_ROOM` / `LEAVE_ROOM` | Tạo / vào / rời phòng |
| C→S | `START_GAME` | Chủ phòng bắt đầu trận |
| C→S | `ANSWER` | Gửi đáp án của câu hiện tại |
| C→S | `PLAY_AGAIN` | Chủ phòng đưa phòng về trạng thái chờ |
| C→S | `PING` | Kiểm tra kết nối |
| S→C | `LOGIN_OK`, `ROOM_UPDATED`, `GAME_STARTING` | Kết quả đăng nhập, trạng thái phòng, trận bắt đầu |
| S→C | `QUESTION`, `QUESTION_RESULT`, `GAME_OVER` | Câu hỏi, công bố đáp án, bảng xếp hạng cuối |
| S→C | `ANSWER_ACCEPTED`, `PONG` | Xác nhận đã nhận đáp án / phản hồi ping |
| S→C | `NOTICE`, `ERROR` | Thông báo / lỗi nghiệp vụ |

Tổng cộng **18 loại message**; `JsonCodec` lo phần mã hoá/giải mã bằng Gson.

---

## 7. Luật chơi và trạng thái phòng

- Phòng 6 ký tự (bỏ các ký tự dễ nhầm như I, O, 0, 1), tối đa **5 người**, tối thiểu **2 người** mới bắt đầu.
- Chỉ **chủ phòng** (người tạo) được `START_GAME` và `PLAY_AGAIN`.
- Trạng thái phòng: `WAITING → PLAYING → FINISHED → (PLAY_AGAIN) → WAITING`.
- Mỗi trận **10 câu** ngẫu nhiên, mỗi câu **15 giây**, trả lời đúng **+100 điểm**, trả lời xong **không đổi được**.
- Hết giờ hoặc tất cả cùng trả lời → server công bố đáp án đúng, chờ **3,5 giây** rồi sang câu tiếp.
- Điểm và thứ hạng cuối trận được lưu vào `game_players`; từng câu trả lời lưu vào `player_answers`.

---

## 8. Chạy nhiều máy trong LAN

1. Máy chủ chạy `run-server.bat`, xem IP LAN hiển thị trên cửa sổ server (ví dụ `192.168.1.10`).
2. Mở firewall cho các cổng (PowerShell – Administrator):

```bat
netsh advfirewall firewall add rule name="QuizGame TCP" dir=in action=allow protocol=TCP localport=5050,8080
netsh advfirewall firewall add rule name="QuizGame UDP" dir=in action=allow protocol=UDP localport=5051,5052
netsh advfirewall firewall add rule name="QuizGame RMI" dir=in action=allow protocol=TCP localport=1099,1100
```

3. Máy khách: nhập IP server + cổng `5050`, hoặc bấm **TÌM SERVER TRONG MẠNG LAN** (dùng UDP broadcast).
4. Đăng nhập bằng **nickname khác nhau** (server chặn trùng tên, không phân biệt hoa/thường).
5. Gọi RMI từ máy khác cần cả cổng **1099** và **1100**; server đã đặt `java.rmi.server.hostname` = IP LAN đầu tiên
   (nếu máy có nhiều card mạng, sửa `NetConfig.firstIpv4()` hoặc đổi thứ tự card mạng).

Chạy nhiều client trên **một máy**: mở nhiều cửa sổ `run-client.bat` hoặc `run-demo-clients.bat`, đăng nhập `An`, `Binh`, `Chi`.

---

## 9. Kiểm thử đã thực hiện

Kịch bản tự động: 2 client TCP + UDP discovery + HTTP + RMI — viết trong `test/TestGame.java`,
chạy bằng `run-test.bat` (server được khởi động ngay trong tiến trình test).
Test **không tự truy vấn MySQL**; dữ liệu được ghi qua luồng game của server.

| Hạng mục | Kết quả thực tế |
|---|---|
| Biên dịch | `javac 17`, 49 file trong `src/`, exit code 0; `bin/` có 53 class |
| Đăng nhập / tạo phòng / vào phòng | `LOGIN_OK`, `ROOM_UPDATED` đúng mã phòng, danh sách và chủ phòng |
| Trận 10 câu | Nhận đủ `QUESTION` 1→10, `QUESTION_RESULT`, `GAME_OVER` |
| Chấm điểm | `TestGame` chỉ in `ANSWER_ACCEPTED`/`GAME_OVER`; **không assert điểm từng câu**. Điểm +100 được quan sát qua dữ liệu trận mẫu |
| `PLAY_AGAIN` | Có log `state=WAITING`; **chưa assert điểm reset trong test** |
| UDP discovery | Nhận `QUIZ_SERVER|...|<IP>|5050|8080`; client dùng IP + cổng TCP |
| HTTP admin | Basic Auth đúng → 200; không auth → 401; `/delete` bằng GET → 405; POST thiếu CSRF → 403 (kiểm tra bằng `P0Check`/curl) |
| RMI | Gọi được `totalGames`, `bestScore`, `topPlayers`; test chỉ in giá trị, **không assert** |
| MySQL | Baseline hiện tại: 4 trận, 9 dòng `game_players`, 90 dòng `player_answers`, 14 câu active |
| GUI | `ServerMain` và `ClientMain` mở ổn định khi kiểm tra thủ công; chưa có screenshot trong repo |

**Chưa kiểm chứng:** LAN 2 máy, RMI xuyên máy, multicast xuyên máy, tắt MySQL giữa trận.
Các mục này chỉ là thiết kế/suy luận từ code, không phải kết quả đã chạy.

---

## 10. Sự cố thường gặp

| Hiện tượng | Nguyên nhân / cách xử lý |
|---|---|
| `Communications link failure` | MySQL chưa chạy → bật XAMPP MySQL hoặc `start-mysql.bat`; kiểm tra user/password trong `Database.java` |
| `Address already in use` (5050/8080/1099) | Cổng đang bị tiến trình khác dùng → tắt tiến trình cũ hoặc đổi cổng trong `NetConfig` |
| Client báo "Nickname đang được sử dụng" | Cùng tên đang online (kể cả khác hoa/thường) → dùng tên khác |
| Client không kết nối được từ máy khác | Firewall chặn 5050, hoặc nhập nhầm IP → mở firewall như mục 8 |
| "Không tìm thấy server" khi bấm tìm LAN | UDP broadcast bị switch/Wi-Fi chặn → nhập IP thủ công |
| RMI `ConnectException` từ máy khác | Chặn cổng 1099/1100, hoặc `hostname` RMI đang là IP sai → đổi IP ở mục 8 |
| Bảng xếp hạng trống | Chưa chơi xong trận nào, hoặc DB chưa import |
| Câu hỏi vẫn hiện dù chưa import DB | `QuestionService` dùng 12 câu hỏi dự phòng và ghi log cảnh báo |

---

## 11. Hạn chế (ghi nhận trung thực)

- Đăng nhập chỉ bằng nickname, **không có mật khẩu** (phục vụ thống kê, không phải hệ thống tài khoản).
- Điểm cố định **+100/câu**, không cộng thêm điểm theo tốc độ trả lời.
- Chấm điểm nằm trong `GameSession` (không tách lớp `ScoreService`) để giữ số lớp tối thiểu.
- Không có cơ chế kết nối lại giữa trận: rớt mạng thì phải vào phòng mới.
- Multicast mang tính minh hoạ (thông báo trận), phụ thuộc thiết bị mạng; đã có cờ tắt/bật.
- Web admin dùng **HTTP thường (chưa TLS)**; đã có Basic Auth `admin/admin123`, CSRF token và `/save` `/delete` chỉ nhận POST. Tài khoản mặc định chỉ dùng cho demo, đổi bằng `-Dquiz.admin.user` / `-Dquiz.admin.password`.
- RMI đã cấu hình cho LAN và kiểm thử qua localhost; khi demo 2 máy thật cần mở cổng theo mục 8.

---

## 12. Tài liệu tham khảo

- Oracle Java SE 17 API — `java.net`, `java.rmi`, `com.sun.net.httpserver`
- Oracle JDBC / MySQL Connector-J 8.4 Reference
- Gson 2.10 User Guide
- Slide bài giảng Lập trình mạng (TCP/UDP/Multicast/RMI/HTTP)
- `docs/BAO-CAO.md`: khung báo cáo và bộ câu hỏi – đáp án bảo vệ đồ án
