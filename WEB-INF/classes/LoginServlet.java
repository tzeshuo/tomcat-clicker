import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        PrintWriter out = res.getWriter();

        String email = trim(req.getParameter("email")).toLowerCase();
        String password = trim(req.getParameter("password"));

        if (email.isEmpty() || password.isEmpty()) {
            res.setStatus(400);
            out.print("{\"error\":\"email and password are required.\"}");
            return;
        }

        String sql = "SELECT id, name, email FROM users WHERE email = ? AND password = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            UserAuthUtil.ensureUsersTable(conn);
            ps.setString(1, email);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    res.setStatus(401);
                    out.print("{\"error\":\"invalid credentials.\"}");
                    return;
                }

                HttpSession session = req.getSession(true);
                session.setAttribute("user_id", rs.getInt("id"));
                session.setAttribute("user_name", rs.getString("name"));
                session.setAttribute("user_email", rs.getString("email"));

                out.print("{\"success\":true,\"name\":\""
                        + UserAuthUtil.escapeJson(rs.getString("name"))
                        + "\",\"email\":\"" + UserAuthUtil.escapeJson(rs.getString("email")) + "\"}");
            }

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + UserAuthUtil.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
