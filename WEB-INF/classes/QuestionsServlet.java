import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

/**
 * GET /api/questions
 * Returns all questions as a JSON array.
 */
@WebServlet("/api/questions")
public class QuestionsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        // Allow the front-end (served separately) to call this endpoint
        res.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = res.getWriter();
        StringBuilder json = new StringBuilder("[");

        String sql = "SELECT questionNo, question_text FROM questions ORDER BY questionNo";

        try (Connection conn = DBConnection.getConnection();
             Statement  stmt = conn.createStatement();
             ResultSet  rs   = stmt.executeQuery(sql)) {

            boolean first = true;
            while (rs.next()) {
                if (!first) json.append(",");
                first = false;
                json.append("{")
                    .append("\"questionNo\":").append(rs.getInt("questionNo")).append(",")
                    .append("\"question_text\":\"").append(escape(rs.getString("question_text"))).append("\"")
                    .append("}");
            }

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + escape(e.getMessage()) + "\"}");
            return;
        }

        json.append("]");
        out.print(json.toString());
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
