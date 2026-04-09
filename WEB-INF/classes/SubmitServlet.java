import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

/**
 * GET /api/submit?questionNo=1&choice=b
 *
 * Inserts a student response into the responses table.
 */
@WebServlet("/api/submit")
public class SubmitServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = res.getWriter();

        String questionNoStr = req.getParameter("questionNo");
        String choice        = req.getParameter("choice");

        // ── Validation ────────────────────────────────────────────────────
        if (choice == null || choice.trim().isEmpty()) {
            res.setStatus(400);
            out.print("{\"error\":\"choice is required.\"}");
            return;
        }
        if (!choice.matches("[a-zA-Z]")) {
            res.setStatus(400);
            out.print("{\"error\":\"choice must be a single letter.\"}");
            return;
        }

        // For /select?choice=x (from Android), default questionNo to 1.
        int questionNo = 1;
        if (questionNoStr != null && !questionNoStr.trim().isEmpty()) {
            try {
                questionNo = Integer.parseInt(questionNoStr);
            } catch (NumberFormatException e) {
                res.setStatus(400);
                out.print("{\"error\":\"questionNo must be an integer.\"}");
                return;
            }
        }

        // ── Insert ────────────────────────────────────────────────────────
        String sql = "INSERT INTO responses (questionNo, choice) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, questionNo);
            ps.setString(2, choice.toLowerCase());
            ps.executeUpdate();

            out.print("{\"success\":true,\"message\":\"Response '"
                      + choice.toLowerCase() + "' recorded for question " + questionNo + ".\"}");

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage().replace("\"", "\\\"") + "\"}");
        }
    }
}
