package de.myblog.service;

import de.myblog.model.User;
import de.myblog.util.DB;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserService {

    /**
     * Unsalted SHA-256-Hex, passend zum geteilten Tomcat-Realm (server.xml,
     * MessageDigestCredentialHandler algorithm="SHA-256" iterations="1" saltLength="0") -- der
     * tatsaechliche Login-Pfad geht ueber req.login() -> diesen Container-Realm, nicht ueber
     * diese Klasse. Ein hier abweichender Hash (z.B. BCrypt) wuerde der Realm nie verifizieren
     * koennen; ein so angelegter Account koennte sich in keiner der Apps einloggen.
     */
    private static String hash(String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public User findByUsername(String username) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id,username,display_name,email,password_hash,avatar_url,created_at FROM users WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User findById(int id) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id,username,display_name,email,password_hash,avatar_url,created_at FROM users WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User create(String username, String displayName, String email, String rawPassword) throws SQLException {
        String hash = hash(rawPassword);
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO users (username,display_name,email,password_hash) VALUES (?,?,?,?) RETURNING id",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, displayName);
            ps.setString(3, email);
            ps.setString(4, hash);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    User created = findById(rs.getInt(1));
                    // Ohne die Rolle USER kann sich der neue Account nirgends einloggen -- der
                    // Container-Realm prueft auth-constraint role-name="USER" gegen user_roles.
                    addRole(username, "USER");
                    return created;
                }
            }
        }
        return null;
    }

    public List<String> listRoles(String username) throws SQLException {
        List<String> roles = new ArrayList<>();
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT role_name FROM user_roles WHERE username=? ORDER BY role_name")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) roles.add(rs.getString("role_name"));
            }
        }
        return roles;
    }

    public void addRole(String username, String role) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO user_roles (username, role_name) VALUES (?,?) ON CONFLICT DO NOTHING")) {
            ps.setString(1, username);
            ps.setString(2, role);
            ps.executeUpdate();
        }
    }

    public void removeRole(String username, String role) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM user_roles WHERE username=? AND role_name=?")) {
            ps.setString(1, username);
            ps.setString(2, role);
            ps.executeUpdate();
        }
    }

    /** Anzahl Accounts, die aktuell die Rolle ADMIN halten -- fuer die Aussperr-Sperre. */
    public int countUsersWithRole(String role) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(DISTINCT username) FROM user_roles WHERE role_name=?")) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public List<User> listAll() throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id,username,display_name,email,password_hash,avatar_url,created_at FROM users ORDER BY username")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** Rolle des Users in einem Blog, null wenn kein Mitglied. */
    public String getRoleInBlog(int userId, int blogId) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT role FROM blog_members WHERE user_id=? AND blog_id=?")) {
            ps.setInt(1, userId);
            ps.setInt(2, blogId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("role") : null;
            }
        }
    }

    public void resetPassword(int userId, String rawPassword) throws SQLException {
        String hash = hash(rawPassword);
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE users SET password_hash=? WHERE id=?")) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateProfile(int userId, String displayName, String email) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE users SET display_name=?, email=? WHERE id=?")) {
            ps.setString(1, displayName);
            ps.setString(2, email);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    /** Hartes Loeschen -- wirft SQLException (FK-Constraint), solange der User noch Blogs/
     *  Artikel/Kommentare besitzt (schema.sql hat dort bewusst kein ON DELETE CASCADE). */
    public void delete(int userId) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id=?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id          = rs.getInt("id");
        u.username    = rs.getString("username");
        u.displayName = rs.getString("display_name");
        u.email       = rs.getString("email");
        u.passwordHash= rs.getString("password_hash");
        u.avatarUrl   = rs.getString("avatar_url");
        Timestamp ts  = rs.getTimestamp("created_at");
        if (ts != null) u.createdAt = ts.toLocalDateTime();
        return u;
    }
}
