import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Instructor page:
 *   GET  /display
 *   POST /display?action=next
 */
@WebServlet("/display")
public class DisplayServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        String action = req.getParameter("action");
        if (!"next".equalsIgnoreCase(action)) {
            res.sendRedirect("display");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            int current = QuestionStateUtil.getCurrentQuestionNo(conn);
            int next = QuestionStateUtil.getNextOrFirstQuestionNo(conn, current);
            QuestionStateUtil.setCurrentQuestionNo(conn, next);
        } catch (SQLException e) {
            res.setStatus(500);
            res.setContentType("text/plain");
            res.getWriter().print("Failed to move to next question: " + e.getMessage());
            return;
        }

        res.sendRedirect("display");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("text/html");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = res.getWriter();

        int questionNo;
        String questionText = "";
        int total = 0;
        Map<String, Integer> counts = new LinkedHashMap<>();
        String[][] choiceDefs;

        String qSql = "SELECT question_text FROM questions WHERE questionNo = ?";
        String cSql = "SELECT choice, COUNT(*) AS count FROM responses WHERE questionNo = ? GROUP BY choice ORDER BY choice";

        try (Connection conn = DBConnection.getConnection()) {
            questionNo = QuestionStateUtil.getCurrentQuestionNo(conn);
            choiceDefs = getChoiceDefs(questionNo);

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

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("<h3>Database error: " + escapeHtml(e.getMessage()) + "</h3>");
            return;
        }

        out.println("<!doctype html><html><head><meta charset='UTF-8'><title>Clicker Display</title>");
        out.println("<meta http-equiv='refresh' content='5'>");
        out.println("<style>");
        out.println("body{font-family:Segoe UI,Arial,sans-serif;margin:24px;background:#f7fafc;color:#1a202c}");
        out.println(".card{max-width:860px;margin:0 auto;background:#fff;border-radius:12px;padding:20px;box-shadow:0 2px 10px rgba(0,0,0,.08)}");
        out.println("h1{margin:0 0 8px 0}.muted{color:#4a5568}.choices{display:flex;gap:10px;margin:10px 0 16px 0}");
        out.println(".chip{padding:8px 14px;border:1px solid #cbd5e0;border-radius:8px;font-weight:600;background:#edf2f7}");
        out.println("table{width:100%;border-collapse:collapse;margin-top:16px}");
        out.println("th,td{padding:10px;border-bottom:1px solid #e2e8f0;text-align:left}");
        out.println(".bar{height:14px;background:#3182ce;border-radius:8px;display:inline-block}");
        out.println(".actions{display:flex;gap:10px;margin-top:16px}");
        out.println("button{padding:10px 16px;border:none;border-radius:8px;background:#3182ce;color:#fff;font-weight:600;cursor:pointer}");
        out.println("button[disabled]{background:#a0aec0;cursor:not-allowed}");
        out.println("a.btn{padding:10px 16px;border-radius:8px;background:#4a5568;color:#fff;text-decoration:none;display:inline-block}");
        out.println("</style></head><body><div class='card'>");
        out.println("<h1>Current Question " + questionNo + "</h1>");
        out.println("<p class='muted'>" + (questionText.isEmpty() ? "Question text not found." : escapeHtml(questionText)) + "</p>");
        out.println("<div class='choices'>");
        for (String[] def : choiceDefs) {
            out.println("<span class='chip'>" + escapeHtml(def[0].toUpperCase()) + ". " + escapeHtml(def[1]) + "</span>");
        }
        out.println("</div>");
        out.println("<p class='muted'>Students answer from Android app using A/B/C/D. Total responses: " + total + ".</p>");
        out.println("<table><thead><tr><th>Choice</th><th>Count</th><th>Bar</th></tr></thead><tbody>");

        if (total == 0) {
            out.println("<tr><td colspan='3'>No responses yet.</td></tr>");
        }

        int max = 1;
        for (int value : counts.values()) {
            max = Math.max(max, value);
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int count = entry.getValue();
            int width = (int) Math.round((count * 100.0) / max);
            out.println("<tr><td>" + escapeHtml(entry.getKey().toUpperCase()) + "</td><td>" + count + "</td><td><span class='bar' style='width:" + width + "%'></span></td></tr>");
        }

        out.println("</tbody></table>");
        out.println("<div class='actions'>");
        out.println("<form method='post' action='display'>");
        out.println("<input type='hidden' name='action' value='next' />");
        out.println("<button type='submit'>Next Question</button>");
        out.println("</form>");
        out.println("<a class='btn' href='display'>Refresh Now</a>");
        out.println("</div>");
        out.println("</div></body></html>");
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

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
