<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- GET /register -> cette vue. POST /register -> RegisterServlet.
     Paramètres : firstName, lastName, email, phone, address, birthDate (aaaa-mm-jj), password, confirmation.
     Erreurs : Map<String,String> "errors" (clé = nom du champ). Les valeurs saisies sont réaffichées automatiquement. --%>
<c:set var="title" value="Créer un compte" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="auth">
  <header class="auth-top">
    <span class="brand-name">AssurCY<em>2000</em></span>
    <span class="brand-sub">Votre assurance en ligne, 24h/24</span>
  </header>
  <div class="crumb"><a href="${ctx}/login">Accueil</a> » <strong>Créer un compte</strong></div>

  <div class="auth-body">
    <aside class="auth-aside">
      <h1>Créez votre espace client.</h1>
      <p>Une fois votre compte créé, votre agent pourra y rattacher vos contrats d'assurance.</p>
      <div class="side-note">Vos données ne sont utilisées que pour la gestion de vos contrats.</div>
    </aside>

    <main class="auth-main">
      <form class="form auth-card" method="post" action="${ctx}/register" novalidate data-validate>
        <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
        <fieldset>
          <legend>Créer un compte</legend>
          <%@ include file="/WEB-INF/views/common/flash.jspf" %>
          <div class="grid-2">
            <ui:field name="firstName" label="Prénom :" required="true" extra="maxlength='80' autocomplete='given-name'" />
            <ui:field name="lastName" label="Nom :" required="true" extra="maxlength='80' autocomplete='family-name'" />
          </div>
          <ui:field name="email" label="Adresse e-mail :" type="email" required="true" extra="maxlength='150' autocomplete='email'" />
          <div class="grid-2">
            <ui:field name="phone" label="Téléphone :" type="tel" extra="pattern='[+0-9][0-9 .]{5,19}' maxlength='20' autocomplete='tel'" />
            <ui:field name="birthDate" label="Date de naissance :" type="date" required="true" />
          </div>
          <ui:field name="address" label="Adresse postale :" extra="maxlength='255' autocomplete='street-address'" />
          <ui:field name="password" label="Mot de passe :" type="password" required="true"
                    help="8 caractères minimum, dont un chiffre." extra="minlength='8' autocomplete='new-password'" />
          <ui:field name="confirmation" label="Confirmer le mot de passe :" type="password" required="true"
                    extra="minlength='8' data-match='password' autocomplete='new-password'" />
          <div class="between">
            <a href="${ctx}/login" class="small">Déjà inscrit ? Se connecter</a>
            <button type="submit" class="btn btn-primary">Créer mon compte</button>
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
