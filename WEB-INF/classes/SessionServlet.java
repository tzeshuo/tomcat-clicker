import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/session")
public class SessionServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Access-Control-Allow-Origin", "*");
        PrintWriter out = res.getWriter();

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user_id") == null) {
            out.print("{\"loggedIn\":false}");
            return;
        }

        String name = String.valueOf(session.getAttribute("user_name"));
        String email = String.valueOf(session.getAttribute("user_email"));
        out.print("{\"loggedIn\":true,\"name\":\"" + UserAuthUtil.escapeJson(name)
                + "\",\"email\":\"" + UserAuthUtil.escapeJson(email) + "\"}");
    }
}
