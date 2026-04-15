import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JSON API for instructor display page.
 *   GET  /display           -> current question + choices + counts
 *   POST /display?action=next -> move to next question (loops to first)
 */
@WebServlet("/display")
public class DisplayServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);
        PrintWriter out = res.getWriter();

        String action = req.getParameter("action");
        if (!"next".equalsIgnoreCase(action)) {
            res.setStatus(400);
            out.print("{\"error\":\"Unsupported action.\"}");
            return;
        }

        int durationSec = parseDurationSec(req.getParameter("durationSec"));

        try (Connection conn = DBConnection.getConnection()) {
            int current = QuestionStateUtil.getCurrentQuestionNo(conn);
            int next = QuestionStateUtil.getNextOrFirstQuestionNo(conn, current);
            QuestionStateUtil.startQuestionTimer(conn, next, durationSec);
            out.print("{\"success\":true,\"questionNo\":" + next + ",\"durationSec\":" + durationSec + "}");
        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);
        PrintWriter out = res.getWriter();

        String qSql = "SELECT question_text FROM questions WHERE questionNo = ?";
        String cSql = "SELECT choice, COUNT(*) AS count FROM responses WHERE questionNo = ? GROUP BY choice ORDER BY choice";

        try (Connection conn = DBConnection.getConnection()) {
            QuestionStateUtil.TimerSnapshot timer = QuestionStateUtil.getTimerSnapshot(conn);
            int questionNo = timer.currentQuestionNo;
            String questionText = "";
            int total = 0;

            String[][] choiceDefs = getChoiceDefs(questionNo);
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String[] def : choiceDefs) {
                counts.put(def[0], 0);
            }

            try (PreparedStatement ps = conn.prepareStatement(qSql)) {
                ps.setInt(1, questionNo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        questionText = rs.getString("question_text");
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(cSql)) {
                ps.setInt(1, questionNo);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String choice = rs.getString("choice").toLowerCase();
                        int count = rs.getInt("count");
                        total += count;
                        if (counts.containsKey(choice)) {
                            counts.put(choice, count);
                        }
                    }
                }
            }

            StringBuilder json = new StringBuilder("{");
            json.append("\"questionNo\":").append(questionNo).append(",");
            json.append("\"questionText\":\"").append(escapeJson(questionText)).append("\",");
            json.append("\"total\":").append(total).append(",");
            json.append("\"durationSec\":").append(timer.durationSec).append(",");
            json.append("\"timeRemainingSec\":").append(timer.timeRemainingSec).append(",");
            json.append("\"acceptingAnswers\":").append(timer.acceptingAnswers).append(",");
            json.append("\"choices\":[");

            for (int i = 0; i < choiceDefs.length; i++) {
                if (i > 0) json.append(",");
                String key = choiceDefs[i][0];
                String text = choiceDefs[i][1];
                int count = counts.getOrDefault(key, 0);
                json.append("{")
                    .append("\"key\":\"").append(escapeJson(key)).append("\",")
                    .append("\"text\":\"").append(escapeJson(text)).append("\",")
                    .append("\"count\":").append(count)
                    .append("}");
            }

            json.append("]}");
            out.print(json.toString());

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private int parseDurationSec(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return QuestionStateUtil.DEFAULT_DURATION_SEC;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value == 5 || value == 10 || value == 20) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        return QuestionStateUtil.DEFAULT_DURATION_SEC;
    }

    private String[][] getChoiceDefs(int questionNo) {
        switch (questionNo) {
            case 1:
                return new String[][]{
                    {"a", "Captain America"},
                    {"b", "Ironman"},
                    {"c", "Black Widow"},
                    {"d", "Thor"}
                };
            case 2:
                return new String[][]{
                    {"a", "Android"},
                    {"b", "iOS"},
                    {"c", "Both equally"},
                    {"d", "Other"}
                };
            case 3:
                return new String[][]{
                    {"a", "OOP concepts"},
                    {"b", "Database and SQL"},
                    {"c", "Networking and HTTP"},
                    {"d", "Debugging"}
                };
            default:
                return new String[][]{
                    {"a", "Option A"},
                    {"b", "Option B"},
                    {"c", "Option C"},
                    {"d", "Option D"}
                };
        }
    }

    private String escapeJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
