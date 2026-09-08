<%@ page contentType="text/html;charset=UTF-8" %>
<!DOCTYPE html>
<html lang="de">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Admin · Neuer Benutzer · MyBlog</title>
<style>
<%@ include file="admin-common.css" %>
  .content { max-width:860px; }
</style>
</head>
<body>
<%
  String hBlogSlug = "admin"; String hBlogName = "Admin";
  String hBlogLink = request.getContextPath() + "/admin/";
  String hPageTitle = "Neuer Benutzer"; String hTopbarTitle = null;
%>
<%@ include file="/WEB-INF/views/fragments/header-dashboard.jsp" %>
<div class="content">
  <div class="page-header">
    <h1>Neuer Benutzer</h1>
    <a class="btn btn-ghost" href="<%= request.getContextPath() %>/admin/">← Zurück</a>
  </div>

  <% String error = (String) request.getAttribute("error"); %>
  <% if (error != null) { %><div class="error-box"><%= error %></div><% } %>

  <div class="card" style="max-width:520px">
    <form method="post" action="<%= request.getContextPath() %>/admin/users/new">
      <div class="field">
        <label>Benutzername *</label>
        <input type="text" name="username" required autofocus value="<%= request.getParameter("username") != null ? request.getParameter("username") : "" %>">
      </div>
      <div class="field">
        <label>Anzeigename</label>
        <input type="text" name="displayName" value="<%= request.getParameter("displayName") != null ? request.getParameter("displayName") : "" %>">
      </div>
      <div class="field">
        <label>E-Mail</label>
        <input type="email" name="email" value="<%= request.getParameter("email") != null ? request.getParameter("email") : "" %>">
      </div>
      <div class="field">
        <label>Passwort *</label>
        <input type="password" name="password" required>
      </div>
      <div class="field">
        <label>Plattform-Rolle</label>
        <label style="flex-direction:row;align-items:center;gap:8px;text-transform:none;font-size:14px;font-weight:400;color:var(--text)">
          <input type="checkbox" name="platformAdmin" style="width:auto"> Administrator (Zugriff auf die Benutzerverwaltung selbst)
        </label>
        <span style="font-size:12px;color:var(--muted)">Die Rolle USER wird immer automatisch vergeben (sonst kein Login möglich).</span>
      </div>
      <div class="field" style="margin-bottom:24px">
        <label>Blog-Rolle (optional)</label>
        <select name="role" class="role-select" style="width:100%">
          <option value="">— kein Blog-Mitglied —</option>
          <option value="admin">admin</option>
          <option value="author">author</option>
          <option value="contributor">contributor</option>
        </select>
      </div>
      <button class="btn btn-primary" type="submit" style="width:100%">Benutzer anlegen</button>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/views/fragments/site-footer.jsp" %>
<%@ include file="/WEB-INF/views/fragments/site-header-clock.jsp" %>
</body></html>
