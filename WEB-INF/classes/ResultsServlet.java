import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.*;

/**
 * GET /api/results
 *
 * Returns response counts grouped by question and choice.
 */
@WebServlet("/api/results")
public class ResultsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = res.getWriter();

        String sql =
            "SELECT q.questionNo, q.question_text, r.choice, COUNT(r.choice) AS count " +
            "FROM questions q " +
            "LEFT JOIN responses r ON q.questionNo = r.questionNo " +
            "GROUP BY q.questionNo, q.question_text, r.choice " +
            "ORDER BY q.questionNo, r.choice";

        Map<Integer, Map<String, Object>> grouped = new LinkedHashMap<>();

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int qNo = rs.getInt("questionNo");
                String qText = rs.getString("question_text");
                String choice = rs.getString("choice");
                int count = rs.getInt("count");

                grouped.computeIfAbsent(qNo, k -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("questionNo", qNo);
                    m.put("question_text", qText);
                    m.put("choices", new ArrayList<Map<String, Object>>());
                    return m;
                });

                if (choice != null) {
                    Map<String, Object> choiceEntry = new LinkedHashMap<>();
                    choiceEntry.put("choice", choice);
                    choiceEntry.put("count", count);
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> choices =
                        (List<Map<String, Object>>) grouped.get(qNo).get("choices");
                    choices.add(choiceEntry);
                }
            }

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + escape(e.getMessage()) + "\"}");
            return;
        }

        StringBuilder json = new StringBuilder("[");
        boolean firstQ = true;
        for (Map<String, Object> q : grouped.values()) {
            if (!firstQ) json.append(",");
            firstQ = false;

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices =
                (List<Map<String, Object>>) q.get("choices");

            json.append("{")
                .append("\"questionNo\":").append(q.get("questionNo")).append(",")
                .append("\"question_text\":\"").append(escape((String) q.get("question_text"))).append("\",")
                .append("\"choices\":[");

            boolean firstC = true;
            for (Map<String, Object> c : choices) {
                if (!firstC) json.append(",");
                firstC = false;
                json.append("{\"choice\":\"").append(escape(String.valueOf(c.get("choice"))))
                    .append("\",\"count\":").append(c.get("count")).append("}");
            }
            json.append("]}");
        }
        json.append("]");
        out.print(json.toString());
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
