import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/users")
public class UsersServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        PrintWriter out = res.getWriter();

        String sql = "SELECT id, name, email, created_at FROM users ORDER BY id ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            UserAuthUtil.ensureUsersTable(conn);
            try (ResultSet rs = ps.executeQuery()) {
                StringBuilder json = new StringBuilder("[");
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    json.append("{")
                        .append("\"id\":").append(rs.getInt("id")).append(",")
                        .append("\"name\":\"").append(UserAuthUtil.escapeJson(rs.getString("name"))).append("\",")
                        .append("\"email\":\"").append(UserAuthUtil.escapeJson(rs.getString("email"))).append("\",")
                        .append("\"created_at\":\"").append(UserAuthUtil.escapeJson(String.valueOf(rs.getTimestamp("created_at")))).append("\"")
                        .append("}");
                }
                json.append("]");
                out.print(json.toString());
            }

        } catch (SQLException e) {
            res.setStatus(500);
            out.print("{\"error\":\"" + UserAuthUtil.escapeJson(e.getMessage()) + "\"}");
        }
    }
}
