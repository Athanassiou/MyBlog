<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="de.myblog.model.User, java.util.List" %>
<!DOCTYPE html>
<html lang="de">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Admin · Benutzer bearbeiten · MyBlog</title>
<style>
<%@ include file="admin-common.css" %>
  .content { max-width:860px; }
</style>
</head>
<body>
<%
  String hBlogSlug = "admin"; String hBlogName = "Admin";
  String hBlogLink = request.getContextPath() + "/admin/";
  String hPageTitle = "Benutzer bearbeiten"; String hTopbarTitle = null;

  User targetUser = (User) request.getAttribute("targetUser");
  @SuppressWarnings("unchecked") List<String> targetRoles = (List<String>) request.getAttribute("targetRoles");
  boolean isSelf = Boolean.TRUE.equals(request.getAttribute("isSelf"));
  boolean isAdminNow = targetRoles.contains("ADMIN");
%>
<%@ include file="/WEB-INF/views/fragments/header-dashboard.jsp" %>
<div class="content">
  <div class="page-header">
    <h1>Benutzer bearbeiten: <%= targetUser.username %></h1>
    <a class="btn btn-ghost" href="<%= request.getContextPath() %>/admin/users">← Zurück</a>
  </div>

  <% String error = (String) request.getAttribute("error"); %>
  <% if (error != null) { %><div class="error-box"><%= error %></div><% } %>

  <div class="card" style="max-width:520px;margin-bottom:20px">
    <form method="post" action="<%= request.getContextPath() %>/admin/users/<%= targetUser.id %>/edit">
      <div class="field">
        <label>Benutzername</label>
        <input type="text" value="<%= targetUser.username %>" disabled>
      </div>
      <div class="field">
        <label>Anzeigename</label>
        <input type="text" name="displayName" value="<%= targetUser.displayName != null ? targetUser.displayName : "" %>">
      </div>
      <div class="field">
        <label>E-Mail</label>
        <input type="email" name="email" value="<%= targetUser.email != null ? targetUser.email : "" %>">
      </div>
      <div class="field">
        <label>Neues Passwort</label>
        <input type="password" name="password" placeholder="Leer lassen = unverändert">
      </div>
      <div class="field" style="margin-bottom:24px">
        <label>Plattform-Rolle</label>
        <label style="flex-direction:row;align-items:center;gap:8px;text-transform:none;font-size:14px;font-weight:400;color:var(--text)">
          <input type="checkbox" name="platformAdmin" style="width:auto" <%= isAdminNow ? "checked" : "" %> <%= isSelf ? "disabled" : "" %>>
          Administrator (Zugriff auf die Benutzerverwaltung selbst)
        </label>
        <% if (isSelf) { %>
        <span style="font-size:12px;color:var(--muted)">Du kannst dir selbst die Rolle ADMIN nicht entziehen.</span>
        <% } %>
      </div>
      <button class="btn btn-primary" type="submit" style="width:100%">Speichern</button>
    </form>
  </div>

  <% if (!isSelf) { %>
  <div class="card" style="max-width:520px;border-color:#7f1d1d">
    <h2 style="font-size:15px;margin-bottom:12px;color:#f87171">Gefahrenzone</h2>
    <p style="font-size:13px;color:var(--muted);margin-bottom:14px">
      Endgültiges Löschen entfernt den Account unwiderruflich. Falls der Nutzer in myFamilyTree
      Stammbäume besitzt: <code>owner_username</code> ist dort ein reiner String ohne
      Datenbank-Verknüpfung — diese Stammbäume würden verwaisen, ohne dass die Datenbank das
      verhindert. In MyBlog selbst verhindert eine Datenbank-Regel das Löschen, solange noch
      Blogs/Artikel/Kommentare vorhanden sind.
    </p>
    <form method="post" action="<%= request.getContextPath() %>/admin/users/<%= targetUser.id %>/delete"
          onsubmit="return confirm('<%= targetUser.username %>: Account endgültig und unwiderruflich löschen?')">
      <button class="btn btn-danger" type="submit">Endgültig löschen</button>
    </form>
  </div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/fragments/site-footer.jsp" %>
<%@ include file="/WEB-INF/views/fragments/site-header-clock.jsp" %>
</body></html>
