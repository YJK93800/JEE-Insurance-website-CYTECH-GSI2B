<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- GET /login -> cette vue. POST /login (email, password) -> LoginServlet.
     En cas d'échec : request.setAttribute("globalError", "Email ou mot de passe incorrect.") puis forward ici. --%>
<c:set var="title" value="Connexion" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="auth">
  <header class="auth-top">
    <span class="brand-name">AssurCY<em>2000</em></span>
    <span class="brand-sub">Votre assurance en ligne, 24h/24</span>
  </header>
  <div class="crumb">Accueil » <strong>Connexion</strong></div>

  <div class="auth-body">
    <aside class="auth-aside">
      <h1>Vos contrats, vos sinistres, au même endroit.</h1>
      <p>Consultez vos garanties, déclarez un sinistre en quelques minutes et suivez son traitement en temps réel.</p>
      <ul class="auth-list">
        <li>Déclaration de sinistre en ligne</li>
        <li>Suivi du dossier étape par étape</li>
        <li>Assistant IA pour vos questions</li>
      </ul>
      <div class="side-note">Espace client, agent et administrateur.</div>
    </aside>

    <main class="auth-main">
      <form class="form auth-card" method="post" action="${ctx}/login" novalidate data-validate>
        <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
        <fieldset>
          <legend>Identification</legend>
          <%@ include file="/WEB-INF/views/common/flash.jspf" %>
          <ui:field name="email" label="Adresse e-mail :" type="email" required="true" extra="autocomplete='username'" />
          <ui:field name="password" label="Mot de passe :" type="password" required="true" extra="autocomplete='current-password'" />
          <div class="between">
            <a href="${ctx}/register" class="small">Créer un compte client</a>
            <button type="submit" class="btn btn-primary">Se connecter</button>
          </div>
        </fieldset>
      </form>
    </main>
  </div>

  <footer class="auth-foot">© 2026 AssurCY2000 — Mentions légales | Plan du site | Contact<br>Site optimisé pour une résolution de 1024×768</footer>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
