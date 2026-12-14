package quizgame.server.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import quizgame.server.ServerContext;
import quizgame.server.dao.QuestionDao;
import quizgame.server.game.Question;

public class QuestionService {

    private static final String[] FALLBACK = {
            "Giao thức nào đảm bảo dữ liệu đến đúng thứ tự và không bị mất?|UDP|TCP|HTTP|ICMP|B|Lập trình mạng",
            "Lớp nào trong Java dùng để server lắng nghe kết nối TCP?|Socket|DatagramSocket|ServerSocket|MulticastSocket|C|Lập trình mạng",
            "Đặc điểm chính của UDP là gì?|Có kiểm tra thứ tự gói tin|Không đảm bảo tin cậy nhưng nhanh|Bắt tay 3 bước|Tự truyền lại gói mất|B|Lập trình mạng",
            "Địa chỉ multicast IPv4 thuộc dải nào?|10.0.0.0 - 10.255.255.255|224.0.0.0 - 239.255.255.255|127.0.0.0 - 127.255.255.255|192.168.0.0 - 192.168.255.255|B|Lập trình mạng",
            "Cổng mặc định của giao thức HTTP là?|21|25|80|443|C|Mạng máy tính",
            "Phương thức HTTP nào dùng để gửi dữ liệu biểu mẫu lên server?|GET|POST|HEAD|TRACE|B|Lập trình mạng",
            "Java RMI cho phép lập trình viên làm gì?|Gọi phương thức của đối tượng ở máy khác|Nén dữ liệu|Mã hóa đường truyền|Chia sẻ file|A|Lập trình mạng",
            "Trong mô hình TCP/IP, giao thức IP nằm ở tầng nào?|Ứng dụng|Giao vận|Internet|Truy cập mạng|C|Mạng máy tính",
            "Trong mô hình Client-Server, ai quyết định dữ liệu cuối cùng?|Client|Server|Cả hai|Router|B|Lập trình mạng",
            "Dải cổng (port) hợp lệ của TCP/UDP là?|0 - 1023|0 - 65535|1 - 32767|1024 - 65535|B|Lập trình mạng",
            "Trong JDBC, đối tượng nào đại diện cho một kết nối tới database?|Statement|ResultSet|Connection|Driver|C|Cơ sở dữ liệu",
            "Mạng ngang hàng (P2P) có đặc điểm gì?|Mỗi máy vừa là client vừa là server|Chỉ có một server trung tâm|Không chia sẻ dữ liệu|Bắt buộc dùng HTTP|A|Lập trình mạng"
    };

    private final ServerContext ctx;
    private final QuestionDao dao = new QuestionDao();

    public QuestionService(ServerContext ctx) {
        this.ctx = ctx;
    }

    public List<Question> pick(int count) {
        List<Question> all = new ArrayList<>(loadAll());
        Collections.shuffle(all);
        if (all.size() > count) {
            return new ArrayList<>(all.subList(0, count));
        }
        return all;
    }

    public List<Question> loadAll() {
        try {
            List<Question> list = dao.findAll();
            if (!list.isEmpty()) {
                return list;
            }
            ctx.log("Bảng questions rỗng - dùng bộ câu hỏi dự phòng");
        } catch (SQLException e) {
            ctx.log("Không đọc được bảng questions: " + e.getMessage());
            ctx.log("ĐANG DÙNG BỘ CÂU HỎI DỰ PHÒNG (không có database)");
        }
        return fallback();
    }

    public List<Question> dbAll() throws SQLException {
        return dao.findAll();
    }

    public Question find(int id) throws SQLException {
        return dao.findById(id);
    }

    public void save(Question question) throws SQLException {
        dao.save(question);
    }

    public void delete(int id) throws SQLException {
        dao.delete(id);
    }

    private List<Question> fallback() {
        List<Question> list = new ArrayList<>();
        for (String line : FALLBACK) {
            String[] parts = line.split("\\|");
            Question question = new Question();
            question.content = parts[0];
            question.options = new String[] { parts[1], parts[2], parts[3], parts[4] };
            question.correctIndex = parts[5].charAt(0) - 'A';
            question.topic = parts[6];
            list.add(question);
        }
        return list;
    }
}
