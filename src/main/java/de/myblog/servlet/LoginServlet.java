package de.myblog.servlet;

import de.myblog.model.User;
import de.myblog.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;

public class LoginServlet extends HttpServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (req.getUserPrincipal() != null) {
            resp.sendRedirect(target(req));
            return;
        }
        req.getRequestDispatcher("/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // Schon angemeldet (z.B. per SSO aus einem anderen Tab): req.login() würde dann eine
        // Exception werfen und fälschlich "Passwort falsch" anzeigen.
        if (req.getUserPrincipal() != null) {
            resp.sendRedirect(target(req));
            return;
        }
        String username = req.getParameter("username");
        String password = req.getParameter("password");

        try {
            req.login(username, password);

            User user = userService.findByUsername(username);
            if (user != null) {
                HttpSession s = req.getSession(true);
                s.setAttribute("userId",      user.id);
                s.setAttribute("username",    user.username);
                s.setAttribute("displayName", user.displayName);
            }

            resp.sendRedirect(target(req));

        } catch (Exception e) {
            req.setAttribute("error", "Benutzername oder Passwort falsch.");
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        }
    }

    // Nur lokale Pfade zulassen: "//host", Backslashes und Steuerzeichen deutet der Browser
    // sonst als Sprung auf eine fremde Seite (Open Redirect).
    private String target(HttpServletRequest req) {
        String next = req.getParameter("next");
        if (next != null && next.startsWith("/") && !next.startsWith("//")
                && next.indexOf('\\') < 0 && next.chars().noneMatch(c -> c < 0x20)) {
            return next;
        }
        return req.getContextPath() + "/dashboard/";
    }
}
