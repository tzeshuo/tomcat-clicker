import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        PrintWriter out = res.getWriter();

        String name = trim(req.getParameter("name"));
        String email = trim(req.getParameter("email")).toLowerCase();
        String password = trim(req.getParameter("password"));

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            res.setStatus(400);
            out.print("{\"error\":\"name, email and password are required.\"}");
            return;
        }
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            res.setStatus(400);
            out.print("{\"error\":\"invalid email format.\"}");
            return;
        }
        if (password.length() < 4) {
            res.setStatus(400);
            out.print("{\"error\":\"password must be at least 4 characters.\"}");
            return;
        }

        String sql = "INSERT INTO users (name, email, password) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            UserAuthUtil.ensureUsersTable(conn);
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.executeUpdate();

            out.print("{\"success\":true,\"message\":\"Registration successful.\"}");

        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("duplicate")) {
                res.setStatus(409);
                out.print("{\"error\":\"email already registered.\"}");
                return;
            }
            res.setStatus(500);
            out.print("{\"error\":\"" + UserAuthUtil.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
