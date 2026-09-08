package de.myblog.servlet;

import de.myblog.model.Blog;
import de.myblog.model.User;
import de.myblog.service.BlogService;
import de.myblog.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * /admin/                       → Redirect auf /admin/blogs/
 * /admin/users                  → Benutzerübersicht (nur Plattform-Rolle ADMIN)
 * /admin/users/new              → Benutzer anlegen (nur ADMIN)
 * /admin/users/{id}/edit        → Benutzer bearbeiten (nur ADMIN)
 * /admin/users/{id}/deactivate  → alle user_roles entfernen, reversibel (POST, nur ADMIN)
 * /admin/users/{id}/delete      → hartes Löschen (POST, nur ADMIN)
 * /admin/blogs/                 → Alle Blogs
 * /admin/blogs/new              → Blog anlegen
 * /admin/blogs/{id}/edit        → Blog bearbeiten
 * /admin/members/{blogId}       → Mitglieder eines Blogs
 * /admin/members/{blogId}/add   → Mitglied hinzufügen (POST)
 * /admin/members/{blogId}/{uid}/role   → Rolle ändern (POST)
 * /admin/members/{blogId}/{uid}/remove → Entfernen (POST)
 */
public class AdminServlet extends HttpServlet {

    private final UserService userService = new UserService();
    private final BlogService blogService = new BlogService();

    // ─── Auth-Guard ───────────────────────────────────────────────
    // Platform-Admin = eingeloggt (jeder kann eigene Blogs verwalten).
    // Die Benutzerverwaltung selbst (/admin/users*) ist zusaetzlich auf die Plattform-Rolle
    // ADMIN beschraenkt (request.isUserInRole -- containergestuetzt, nicht nur App-Code, siehe
    // web.xml security-constraint fuer /admin/users*). Spezielle Blog-Operationen pruefen ihre
    // eigene Blog-Rolle per DB wie bisher (anderes Konzept, siehe hasRoleInBlog).

    private boolean isLoggedIn(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s != null && s.getAttribute("userId") != null;
    }

    private int userId(HttpServletRequest req) {
        return (int) req.getSession().getAttribute("userId");
    }

    private String username(HttpServletRequest req) {
        return (String) req.getSession().getAttribute("username");
    }

    private boolean hasRoleInBlog(int blogId, HttpServletRequest req, String... allowed) {
        try {
            String role = userService.getRoleInBlog(userId(req), blogId);
            if (role == null) return false;
            for (String a : allowed) if (a.equals(role)) return true;
            return false;
        } catch (Exception e) { return false; }
    }

    /** App-seitige Zusatzpruefung neben der containergestuetzten web.xml-Constraint auf
     *  /admin/users* -- guenstige zweite Absicherung, klarere Fehlermeldung im Log. */
    private boolean isAdmin(HttpServletRequest req) {
        return req.isUserInRole("ADMIN");
    }

    // ─── GET ──────────────────────────────────────────────────────

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        if (!isLoggedIn(req)) { resp.sendRedirect(req.getContextPath() + "/login"); return; }

        String sub = subPath(req);
        if (sub.startsWith("users") && !isAdmin(req)) { resp.sendError(403); return; }

        try {
            if (sub.isEmpty()) {
                resp.sendRedirect(req.getContextPath() + "/admin/blogs/");

            } else if (sub.equals("users")) {
                List<User> users = userService.listAll();
                Map<String, List<String>> roles = new HashMap<>();
                for (User u : users) roles.put(u.username, userService.listRoles(u.username));
                req.setAttribute("users", users);
                req.setAttribute("roles", roles);
                req.setAttribute("currentUsername", username(req));
                req.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(req, resp);

            } else if (sub.equals("users/new")) {
                req.setAttribute("blogs", blogService.listPublic());
                req.getRequestDispatcher("/WEB-INF/views/admin/user-form.jsp").forward(req, resp);

            } else if (sub.matches("users/\\d+/edit")) {
                int id = Integer.parseInt(sub.split("/")[1]);
                User target = userService.findById(id);
                if (target == null) { resp.sendError(404); return; }
                req.setAttribute("targetUser", target);
                req.setAttribute("targetRoles", userService.listRoles(target.username));
                req.setAttribute("isSelf", target.id == userId(req));
                req.getRequestDispatcher("/WEB-INF/views/admin/user-edit.jsp").forward(req, resp);

            } else if (sub.equals("blogs") || sub.equals("blogs/")) {
                req.setAttribute("blogs", blogService.listAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/blogs.jsp").forward(req, resp);

            } else if (sub.equals("blogs/new")) {
                req.getRequestDispatcher("/WEB-INF/views/admin/blog-form.jsp").forward(req, resp);

            } else if (sub.matches("blogs/\\d+/edit")) {
                int id = Integer.parseInt(sub.split("/")[1]);
                Blog blog = blogService.findById(id);
                if (blog == null) { resp.sendError(404); return; }
                req.setAttribute("blog", blog);
                req.getRequestDispatcher("/WEB-INF/views/admin/blog-form.jsp").forward(req, resp);

            } else if (sub.matches("members/\\d+")) {
                int blogId = Integer.parseInt(sub.split("/")[1]);
                if (!hasRoleInBlog(blogId, req, "owner", "admin")) { resp.sendError(403); return; }
                req.setAttribute("blog", blogService.findById(blogId));
                req.setAttribute("members", blogService.listMembers(blogId));
                req.setAttribute("allUsers", userService.listAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/members.jsp").forward(req, resp);

            } else {
                resp.sendError(404);
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    // ─── POST ─────────────────────────────────────────────────────

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        if (!isLoggedIn(req)) { resp.sendError(403); return; }

        String sub = subPath(req);
        if (sub.startsWith("users") && !isAdmin(req)) { resp.sendError(403); return; }

        try {
            if (sub.equals("users/new")) {
                handleCreateUser(req, resp);

            } else if (sub.matches("users/\\d+/edit")) {
                handleEditUser(Integer.parseInt(sub.split("/")[1]), req, resp);

            } else if (sub.matches("users/\\d+/deactivate")) {
                handleDeactivateUser(Integer.parseInt(sub.split("/")[1]), req, resp);

            } else if (sub.matches("users/\\d+/delete")) {
                handleDeleteUser(Integer.parseInt(sub.split("/")[1]), req, resp);

            } else if (sub.equals("blogs/new")) {
                handleCreateBlog(req, resp);

            } else if (sub.matches("blogs/\\d+/edit")) {
                int id = Integer.parseInt(sub.split("/")[1]);
                if (!hasRoleInBlog(id, req, "owner", "admin")) { resp.sendError(403); return; }
                blogService.update(id,
                        req.getParameter("name"),
                        req.getParameter("description"),
                        req.getParameter("accentColor"),
                        req.getParameter("visibility"),
                        "on".equals(req.getParameter("showPlatformHeader")));
                resp.sendRedirect(req.getContextPath() + "/admin/blogs/");

            } else if (sub.matches("members/\\d+/add")) {
                int blogId = Integer.parseInt(sub.split("/")[1]);
                if (!hasRoleInBlog(blogId, req, "owner", "admin")) { resp.sendError(403); return; }
                blogService.addMember(blogId, Integer.parseInt(req.getParameter("userId")), req.getParameter("role"));
                resp.sendRedirect(req.getContextPath() + "/admin/members/" + blogId);

            } else if (sub.matches("members/\\d+/\\d+/role")) {
                String[] p = sub.split("/");
                int blogId = Integer.parseInt(p[1]), memberId = Integer.parseInt(p[2]);
                if (!hasRoleInBlog(blogId, req, "owner", "admin")) { resp.sendError(403); return; }
                String current = userService.getRoleInBlog(memberId, blogId);
                if (!"owner".equals(current))
                    blogService.updateMemberRole(blogId, memberId, req.getParameter("role"));
                resp.sendRedirect(req.getContextPath() + "/admin/members/" + blogId);

            } else if (sub.matches("members/\\d+/\\d+/remove")) {
                String[] p = sub.split("/");
                int blogId = Integer.parseInt(p[1]), memberId = Integer.parseInt(p[2]);
                if (!hasRoleInBlog(blogId, req, "owner", "admin")) { resp.sendError(403); return; }
                String current = userService.getRoleInBlog(memberId, blogId);
                if (!"owner".equals(current))
                    blogService.removeMember(blogId, memberId);
                resp.sendRedirect(req.getContextPath() + "/admin/members/" + blogId);

            } else {
                resp.sendError(404);
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    // ─── Handler ──────────────────────────────────────────────────

    private void handleCreateUser(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            req.setAttribute("error", "Benutzername und Passwort sind Pflichtfelder.");
            req.setAttribute("blogs", blogService.listPublic());
            req.getRequestDispatcher("/WEB-INF/views/admin/user-form.jsp").forward(req, resp);
            return;
        }
        User created = userService.create(username.trim(), req.getParameter("displayName"),
                req.getParameter("email"), password);
        if (created == null) {
            req.setAttribute("error", "Benutzername oder E-Mail bereits vergeben.");
            req.setAttribute("blogs", blogService.listPublic());
            req.getRequestDispatcher("/WEB-INF/views/admin/user-form.jsp").forward(req, resp);
            return;
        }
        // Plattform-Rolle USER wird bereits in userService.create() gesetzt (sonst koennte sich
        // der neue Account nirgends einloggen); ADMIN ist hier optional und zusaetzlich.
        if ("on".equals(req.getParameter("platformAdmin"))) {
            userService.addRole(created.username, "ADMIN");
        }
        String role   = req.getParameter("role");
        String blogIdStr = req.getParameter("blogId");
        if (role != null && !role.isBlank() && blogIdStr != null && !blogIdStr.isBlank()) {
            blogService.addMember(Integer.parseInt(blogIdStr), created.id, role);
        }
        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }

    private void handleEditUser(int id, HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User target = userService.findById(id);
        if (target == null) { resp.sendError(404); return; }

        userService.updateProfile(id, req.getParameter("displayName"), req.getParameter("email"));

        String newPassword = req.getParameter("password");
        if (newPassword != null && !newPassword.isBlank()) {
            userService.resetPassword(id, newPassword);
        }

        boolean wantsAdmin = "on".equals(req.getParameter("platformAdmin"));
        boolean isAdminNow = userService.listRoles(target.username).contains("ADMIN");
        boolean isSelf = target.id == userId(req);
        if (isAdminNow && !wantsAdmin) {
            // Letzte verbleibende ADMIN-Rolle nicht entfernbar -- wuerde die gesamte Plattform
            // aussperren, da niemand mehr /admin/users erreichen koennte, um es zu korrigieren.
            if (isSelf) {
                req.setAttribute("error", "Du kannst dir nicht selbst die Rolle ADMIN entziehen.");
            } else if (userService.countUsersWithRole("ADMIN") <= 1) {
                req.setAttribute("error", "Die letzte verbleibende ADMIN-Rolle kann nicht entfernt werden.");
            } else {
                userService.removeRole(target.username, "ADMIN");
            }
        } else if (!isAdminNow && wantsAdmin) {
            userService.addRole(target.username, "ADMIN");
        }

        if (req.getAttribute("error") != null) {
            req.setAttribute("targetUser", userService.findById(id));
            req.setAttribute("targetRoles", userService.listRoles(target.username));
            req.setAttribute("isSelf", isSelf);
            req.getRequestDispatcher("/WEB-INF/views/admin/user-edit.jsp").forward(req, resp);
            return;
        }
        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }

    private void handleDeactivateUser(int id, HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User target = userService.findById(id);
        if (target == null) { resp.sendError(404); return; }
        if (target.id == userId(req)) { resp.sendError(400, "Eigenen Account nicht deaktivieren."); return; }
        if (userService.listRoles(target.username).contains("ADMIN")
                && userService.countUsersWithRole("ADMIN") <= 1) {
            resp.sendError(400, "Letzter verbleibender ADMIN-Account kann nicht deaktiviert werden.");
            return;
        }
        // Entfernt saemtliche user_roles-Zeilen -- Passwort/Account bleiben erhalten, der
        // Container-Realm laesst den Login zwar noch zu, aber jede auth-constraint role-name
        // greift dann nirgends mehr (Server-weit sofort ausgesperrt), jederzeit per erneuter
        // Rollenzuweisung reversibel.
        for (String role : userService.listRoles(target.username)) {
            userService.removeRole(target.username, role);
        }
        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }

    private void handleDeleteUser(int id, HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User target = userService.findById(id);
        if (target == null) { resp.sendError(404); return; }
        if (target.id == userId(req)) { resp.sendError(400, "Eigenen Account nicht löschen."); return; }
        try {
            userService.delete(id);
        } catch (java.sql.SQLException e) {
            // FK-Constraint: der User besitzt noch Blogs/Artikel/Kommentare (schema.sql hat dort
            // bewusst kein ON DELETE CASCADE) -- freundliche Fehlermeldung statt HTTP 500.
            req.setAttribute("error", "Kann nicht gelöscht werden: Benutzer besitzt noch Inhalte "
                    + "(Blogs, Artikel oder Kommentare in MyBlog). Vorher übertragen oder löschen.");
            req.setAttribute("users", userService.listAll());
            Map<String, List<String>> roles = new HashMap<>();
            for (User u : userService.listAll()) roles.put(u.username, userService.listRoles(u.username));
            req.setAttribute("roles", roles);
            req.setAttribute("currentUsername", username(req));
            req.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(req, resp);
            return;
        }
        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }

    private void handleCreateBlog(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String slug   = req.getParameter("slug");
        String name   = req.getParameter("name");
        if (slug == null || slug.isBlank() || name == null || name.isBlank()) {
            req.setAttribute("error", "Slug und Name sind Pflichtfelder.");
            req.getRequestDispatcher("/WEB-INF/views/admin/blog-form.jsp").forward(req, resp);
            return;
        }
        Blog blog = blogService.create(slug.trim(), name.trim(),
                req.getParameter("description"), req.getParameter("accentColor"), userId(req));
        resp.sendRedirect(req.getContextPath() + "/admin/blogs/");
    }

    // ─── Hilfsmethoden ───────────────────────────────────────────

    private String subPath(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) return "";
        return info.replaceFirst("^/", "").replaceFirst("/$", "");
    }
}
