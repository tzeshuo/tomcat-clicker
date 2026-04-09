import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;


@WebServlet("/api/count")
public class CountServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = res.getWriter();

        String questionNoStr = req.getParameter("questionNo");
        String choice        = req.getParameter("choice");

        if (questionNoStr == null || choice == null) {
            res.setStatus(400);
            out.print("{\"error\":\"questionNo and choice are required.\"}");
            return;
        }
        if (!choice.matches("[a-zA-Z]")) {
            res.setStatus(400);
            out.print("{\"error\":\"choice must be a single letter.\"}");
            return;
        }

        int questionNo;
        try {
            questionNo = Integer.parseInt(questionNoStr);
        } catch (NumberFormatException e) {
            res.setStatus(400);
            out.print("{\"error\":\"questionNo must be an integer.\"}");
            return;
        }

        String sql = "SELECT COUNT(*) AS total FROM responses WHERE questionNo=? AND choice=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, questionNo);
            ps.setString(2, choice.toLowerCase());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                out.print("{\"questionNo\":" + questionNo
                          + ",\"choice\":\"" + choice.toLowerCase()
                          + "\",\"count\":" + rs.getInt("total") + "}");
            }

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage().replace("\"", "\\\"") + "\"}");
        }
    }
}
