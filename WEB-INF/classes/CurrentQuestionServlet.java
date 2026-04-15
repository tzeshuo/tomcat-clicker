import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/currentquestion")
public class CurrentQuestionServlet extends HttpServlet {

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

        try (Connection conn = DBConnection.getConnection()) {
            QuestionStateUtil.TimerSnapshot timer = QuestionStateUtil.getTimerSnapshot(conn);
            int questionNo = timer.currentQuestionNo;

            String questionText = "";
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT question_text FROM questions WHERE questionNo = ?")) {
                ps.setInt(1, questionNo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        questionText = rs.getString("question_text");
                    }
                }
            }

            out.print("{\"questionNo\":" + questionNo
                    + ",\"question_text\":\"" + escapeJson(questionText) + "\""
                    + ",\"durationSec\":" + timer.durationSec
                    + ",\"timeRemainingSec\":" + timer.timeRemainingSec
                    + ",\"acceptingAnswers\":" + timer.acceptingAnswers
                    + "}");
        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String escapeJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
