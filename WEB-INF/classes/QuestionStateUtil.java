import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class QuestionStateUtil {

    private QuestionStateUtil() {}

    public static int getCurrentQuestionNo(Connection conn) throws SQLException {
        ensureStateTable(conn);
        String selectState = "SELECT current_question_no FROM clicker_state WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(selectState);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("current_question_no");
            }
        }

        int fallback = getFirstQuestionNo(conn);
        String insertState = "INSERT INTO clicker_state (id, current_question_no) VALUES (1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertState)) {
            ps.setInt(1, fallback);
            ps.executeUpdate();
        }
        return fallback;
    }

    public static int getFirstQuestionNo(Connection conn) throws SQLException {
        String sql = "SELECT MIN(questionNo) AS q FROM questions";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getObject("q") != null) {
                return rs.getInt("q");
            }
        }
        return 1;
    }

    public static Integer getNextQuestionNo(Connection conn, int currentQuestionNo) throws SQLException {
        ensureStateTable(conn);
        String sql = "SELECT MIN(questionNo) AS q FROM questions WHERE questionNo > ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentQuestionNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getObject("q") != null) {
                    return rs.getInt("q");
                }
            }
        }
        return null;
    }

    public static int getNextOrFirstQuestionNo(Connection conn, int currentQuestionNo) throws SQLException {
        Integer next = getNextQuestionNo(conn, currentQuestionNo);
        if (next != null) {
            return next;
        }
        return getFirstQuestionNo(conn);
    }

    public static void setCurrentQuestionNo(Connection conn, int questionNo) throws SQLException {
        ensureStateTable(conn);
        String sql = "UPDATE clicker_state SET current_question_no = ? WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, questionNo);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO clicker_state (id, current_question_no) VALUES (1, ?)")) {
                    insert.setInt(1, questionNo);
                    insert.executeUpdate();
                }
            }
        }
    }

    private static void ensureStateTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS clicker_state (" +
                "id INT PRIMARY KEY, " +
                "current_question_no INT NOT NULL" +
                ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}
