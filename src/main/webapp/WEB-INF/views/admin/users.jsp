<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="de.myblog.model.User, java.util.List, java.util.Map" %>
<!DOCTYPE html>
<html lang="de">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Admin · Benutzer · MyBlog</title>
<style>
<%@ include file="admin-common.css" %>
  .content { max-width:1060px; }
</style>
</head>
<body>
<%
  String hBlogSlug = "admin"; String hBlogName = "Admin";
  String hBlogLink = request.getContextPath() + "/admin/";
  String hPageTitle = "Benutzer"; String hTopbarTitle = null;
%>
<%@ include file="/WEB-INF/views/fragments/header-dashboard.jsp" %>
<div class="content">
  <div class="page-header">
    <h1>Benutzer</h1>
    <a class="btn btn-primary" href="<%= request.getContextPath() %>/admin/users/new">+ Neuer Benutzer</a>
  </div>

  <%
    @SuppressWarnings("unchecked") List<User> users = (List<User>) request.getAttribute("users");
    @SuppressWarnings("unchecked") Map<String, List<String>> roles = (Map<String, List<String>>) request.getAttribute("roles");
    String currentUsername = (String) request.getAttribute("currentUsername");
    String error = (String) request.getAttribute("error");
  %>

  <% if (error != null) { %><div class="error-box"><%= error %></div><% } %>

  <div class="table-wrap">
    <table>
      <thead><tr><th>Benutzername</th><th>Name</th><th>E-Mail</th><th>Rollen</th><th>Erstellt</th><th>Aktionen</th></tr></thead>
      <tbody>
      <% for (User u : users) {
           List<String> userRoles = roles.get(u.username);
           boolean isAdminUser = userRoles.contains("ADMIN");
      %>
      <tr>
        <td><strong><%= u.username %></strong><% if (u.username.equals(currentUsername)) { %> <span style="color:var(--muted);font-size:12px">(du)</span><% } %></td>
        <td><%= u.displayName != null ? u.displayName : "—" %></td>
        <td style="color:var(--muted);font-size:13px"><%= u.email != null ? u.email : "—" %></td>
        <td>
          <% if (userRoles.isEmpty()) { %>
          <span style="color:var(--muted);font-size:12px">deaktiviert</span>
          <% } else { for (String r : userRoles) { %>
          <span class="badge badge-platform-<%= r.toLowerCase() %>"><%= r %></span>
          <% } } %>
        </td>
        <td style="color:var(--muted);font-size:12px">
          <%= u.createdAt != null ? u.createdAt.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "—" %>
        </td>
        <td>
          <a class="btn btn-ghost btn-sm" href="<%= request.getContextPath() %>/admin/users/<%= u.id %>/edit">Bearbeiten</a>
          <% if (!u.username.equals(currentUsername)) { %>
          <form method="post" action="<%= request.getContextPath() %>/admin/users/<%= u.id %>/deactivate" style="display:inline">
            <button class="btn btn-ghost btn-sm" type="submit" onclick="return confirm('<%= u.username %>: alle Rollen entfernen und damit den Login-Zugriff sperren? Jederzeit reversibel.')">Deaktivieren</button>
          </form>
          <% } %>
        </td>
      </tr>
      <% } %>
      </tbody>
    </table>
  </div>
</div>
<%@ include file="/WEB-INF/views/fragments/site-footer.jsp" %>
<%@ include file="/WEB-INF/views/fragments/site-header-clock.jsp" %>
</body></html>
