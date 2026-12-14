-- =========================================================
--  Quiz Game Online - Script tao database
--  MySQL / MariaDB (XAMPP). Charset utf8mb4 de luu tieng Viet.
--  Chay: mysql -u root -p < quiz_game.sql
-- =========================================================

DROP DATABASE IF EXISTS quiz_game;
CREATE DATABASE quiz_game DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE quiz_game;

SET NAMES utf8mb4;

-- ---------- Cau hoi + 4 dap an + dap an dung ----------
CREATE TABLE questions (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    content        VARCHAR(500) NOT NULL,
    option_a       VARCHAR(255) NOT NULL,
    option_b       VARCHAR(255) NOT NULL,
    option_c       VARCHAR(255) NOT NULL,
    option_d       VARCHAR(255) NOT NULL,
    correct_option CHAR(1)      NOT NULL,
    topic          VARCHAR(50)  NOT NULL,
    is_active      TINYINT(1)   NOT NULL DEFAULT 1,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------- Nguoi choi (khong mat khau, chi de thong ke) ----------
CREATE TABLE players (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    nickname   VARCHAR(30) NOT NULL UNIQUE,
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------- Lich su tran dau ----------
CREATE TABLE games (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    room_code       CHAR(6)  NOT NULL,
    total_questions INT      NOT NULL,
    player_count    INT      NOT NULL,
    started_at      DATETIME NOT NULL,
    ended_at        DATETIME NULL
) ENGINE=InnoDB;

-- ---------- Ket qua tung nguoi trong tran ----------
CREATE TABLE game_players (
    game_id     INT NOT NULL,
    player_id   INT NOT NULL,
    total_score INT NOT NULL DEFAULT 0,
    final_rank  INT NULL,
    PRIMARY KEY (game_id, player_id),
    CONSTRAINT fk_gp_game   FOREIGN KEY (game_id)   REFERENCES games(id)   ON DELETE CASCADE,
    CONSTRAINT fk_gp_player FOREIGN KEY (player_id) REFERENCES players(id)
) ENGINE=InnoDB;

-- ---------- Chi tiet tung cau tra loi ----------
CREATE TABLE player_answers (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id        INT  NOT NULL,
    player_id      INT  NOT NULL,
    question_id    INT  NULL,           -- NULL khi dùng bộ câu hỏi dự phòng (không có trong bảng questions)
    question_index INT  NOT NULL,
    chosen_option  CHAR(1) NULL,
    is_correct     TINYINT(1) NOT NULL DEFAULT 0,
    answered_ms    INT NULL,
    CONSTRAINT fk_pa_game     FOREIGN KEY (game_id)     REFERENCES games(id)     ON DELETE CASCADE,
    CONSTRAINT fk_pa_player   FOREIGN KEY (player_id)   REFERENCES players(id),
    CONSTRAINT fk_pa_question FOREIGN KEY (question_id) REFERENCES questions(id),
    UNIQUE KEY uk_answer (game_id, player_id, question_index)
) ENGINE=InnoDB;

-- ---------- Du lieu mau: 14 cau hoi ----------
INSERT INTO questions (content, option_a, option_b, option_c, option_d, correct_option, topic) VALUES
('Giao thức nào đảm bảo dữ liệu đến đúng thứ tự và không bị mất?', 'UDP', 'TCP', 'HTTP', 'ICMP', 'B', 'Lập trình mạng'),
('Lớp nào trong Java dùng để server lắng nghe kết nối TCP?', 'Socket', 'DatagramSocket', 'ServerSocket', 'MulticastSocket', 'C', 'Lập trình mạng'),
('Đặc điểm chính của UDP là gì?', 'Có kiểm tra thứ tự gói tin', 'Không đảm bảo tin cậy nhưng nhanh, ít trễ', 'Bắt tay 3 bước trước khi gửi', 'Tự động truyền lại gói bị mất', 'B', 'Lập trình mạng'),
('Địa chỉ multicast IPv4 thuộc dải nào?', '10.0.0.0 - 10.255.255.255', '224.0.0.0 - 239.255.255.255', '127.0.0.0 - 127.255.255.255', '192.168.0.0 - 192.168.255.255', 'B', 'Lập trình mạng'),
('Cổng mặc định của giao thức HTTP là?', '21', '25', '80', '443', 'C', 'Mạng máy tính'),
('Phương thức HTTP nào dùng để gửi dữ liệu biểu mẫu lên server?', 'GET', 'POST', 'HEAD', 'TRACE', 'B', 'Lập trình mạng'),
('Java RMI cho phép lập trình viên làm gì?', 'Gọi phương thức của đối tượng nằm ở máy khác', 'Nén dữ liệu trước khi gửi', 'Mã hóa đường truyền', 'Chia sẻ file qua mạng LAN', 'A', 'Lập trình mạng'),
('Trong mô hình TCP/IP, giao thức IP nằm ở tầng nào?', 'Tầng ứng dụng', 'Tầng giao vận', 'Tầng Internet', 'Tầng truy cập mạng', 'C', 'Mạng máy tính'),
('Trong mô hình Client-Server, ai là nơi quyết định dữ liệu cuối cùng?', 'Client', 'Server', 'Cả hai cùng quyết định', 'Router', 'B', 'Lập trình mạng'),
('Dải cổng (port) hợp lệ của TCP/UDP là?', '0 - 1023', '0 - 65535', '1 - 32767', '1024 - 65535', 'B', 'Lập trình mạng'),
('Trong JDBC, đối tượng nào đại diện cho một kết nối tới database?', 'Statement', 'ResultSet', 'Connection', 'Driver', 'C', 'Cơ sở dữ liệu'),
('Mạng ngang hàng (P2P) có đặc điểm gì?', 'Mỗi máy vừa là client vừa là server', 'Chỉ có một server trung tâm', 'Không thể chia sẻ dữ liệu', 'Bắt buộc dùng HTTP', 'A', 'Lập trình mạng'),
('Cổng mặc định của dịch vụ DNS là?', '53', '67', '110', '161', 'A', 'Mạng máy tính'),
('Lớp nào trong Java dùng để gửi/nhận gói tin UDP?', 'Socket', 'ServerSocket', 'DatagramSocket', 'ServerSocketChannel', 'C', 'Lập trình mạng');
