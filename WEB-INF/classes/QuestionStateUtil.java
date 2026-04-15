import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class QuestionStateUtil {

    public static final int DEFAULT_DURATION_SEC = 10;

    public static class TimerSnapshot {
        public final int currentQuestionNo;
        public final int durationSec;
        public final int timeRemainingSec;
        public final boolean acceptingAnswers;

        public TimerSnapshot(int currentQuestionNo, int durationSec, int timeRemainingSec, boolean acceptingAnswers) {
            this.currentQuestionNo = currentQuestionNo;
            this.durationSec = durationSec;
            this.timeRemainingSec = timeRemainingSec;
            this.acceptingAnswers = acceptingAnswers;
        }
    }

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
        String insertState = "INSERT INTO clicker_state " +
                "(id, current_question_no, question_started_at, question_duration_sec, question_open) " +
                "VALUES (1, ?, NULL, ?, 0)";
        try (PreparedStatement ps = conn.prepareStatement(insertState)) {
            ps.setInt(1, fallback);
            ps.setInt(2, DEFAULT_DURATION_SEC);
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
        String sql = "UPDATE clicker_state SET current_question_no = ?, question_open = 0, question_started_at = NULL WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, questionNo);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO clicker_state " +
                        "(id, current_question_no, question_started_at, question_duration_sec, question_open) " +
                        "VALUES (1, ?, NULL, ?, 0)")) {
                    insert.setInt(1, questionNo);
                    insert.setInt(2, DEFAULT_DURATION_SEC);
                    insert.executeUpdate();
                }
            }
        }
    }

    public static void startQuestionTimer(Connection conn, int questionNo, int durationSec) throws SQLException {
        ensureStateTable(conn);
        String sql = "UPDATE clicker_state SET current_question_no = ?, question_started_at = CURRENT_TIMESTAMP, " +
                "question_duration_sec = ?, question_open = 1 WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, questionNo);
            ps.setInt(2, durationSec);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO clicker_state " +
                        "(id, current_question_no, question_started_at, question_duration_sec, question_open) " +
                        "VALUES (1, ?, CURRENT_TIMESTAMP, ?, 1)")) {
                    insert.setInt(1, questionNo);
                    insert.setInt(2, durationSec);
                    insert.executeUpdate();
                }
            }
        }
    }

    public static TimerSnapshot getTimerSnapshot(Connection conn) throws SQLException {
        ensureStateTable(conn);

        String sql = "SELECT current_question_no, question_started_at, question_duration_sec, question_open " +
                "FROM clicker_state WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {
                int questionNo = getCurrentQuestionNo(conn);
                return new TimerSnapshot(questionNo, DEFAULT_DURATION_SEC, 0, false);
            }

            int questionNo = rs.getInt("current_question_no");
            Timestamp startedAt = rs.getTimestamp("question_started_at");
            int durationSec = rs.getInt("question_duration_sec");
            if (durationSec <= 0) {
                durationSec = DEFAULT_DURATION_SEC;
            }
            boolean open = rs.getBoolean("question_open");
            int remaining = 0;

            if (open && startedAt != null) {
                long endMillis = startedAt.getTime() + (durationSec * 1000L);
                long remainingMillis = endMillis - System.currentTimeMillis();
                if (remainingMillis <= 0) {
                    open = false;
                    remaining = 0;
                    closeTimer(conn);
                } else {
                    remaining = (int) Math.ceil(remainingMillis / 1000.0);
                }
            }

            return new TimerSnapshot(questionNo, durationSec, remaining, open);
        }
    }

    private static void closeTimer(Connection conn) throws SQLException {
        String sql = "UPDATE clicker_state SET question_open = 0 WHERE id = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private static void ensureStateTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS clicker_state (" +
                "id INT PRIMARY KEY, " +
                "current_question_no INT NOT NULL, " +
                "question_started_at TIMESTAMP NULL DEFAULT NULL, " +
                "question_duration_sec INT NOT NULL DEFAULT 10, " +
                "question_open TINYINT(1) NOT NULL DEFAULT 0" +
                ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }

        ensureColumnExists(conn, "question_started_at",
                "ALTER TABLE clicker_state ADD COLUMN question_started_at TIMESTAMP NULL DEFAULT NULL");
        ensureColumnExists(conn, "question_duration_sec",
                "ALTER TABLE clicker_state ADD COLUMN question_duration_sec INT NOT NULL DEFAULT 10");
        ensureColumnExists(conn, "question_open",
                "ALTER TABLE clicker_state ADD COLUMN question_open TINYINT(1) NOT NULL DEFAULT 0");
    }

    private static void ensureColumnExists(Connection conn, String columnName, String alterSql) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(null, null, "clicker_state", columnName)) {
            if (rs.next()) {
                return;
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(alterSql)) {
            ps.executeUpdate();
        }
    }
}
