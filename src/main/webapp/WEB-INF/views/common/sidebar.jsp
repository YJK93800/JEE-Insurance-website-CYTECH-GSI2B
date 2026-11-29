<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- Navigation commune (style « portail 2003 ») : bandeau du haut, onglets selon le rôle, colonne de gauche.
     Les trois blocs sont placés dans la grille de .app par style.css (.sidebar est en display: contents).
     Utilisation : <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="contracts"/></jsp:include>
     Attendu en session : "currentUser" (firstName, lastName, role = CLIENT | AGENT | ADMIN).
     Optionnel en requête : "pendingClaimCount" (badge du menu agent). --%>
<c:set var="u" value="${sessionScope.currentUser}" />
<c:set var="active" value="${param.active}" />
<div class="sidebar">
  <header class="topbar">
    <div class="brand">
      <div class="stack-sm">
        <span class="brand-line">
          <span class="brand-name">AssurCY<em>2000</em></span>
          <c:if test="${u.isAgent()}"><span class="role-tag">AGENT</span></c:if>
          <c:if test="${u.isAdmin()}"><span class="role-tag admin">ADMIN</span></c:if>
        </span>
        <span class="brand-sub">
          <c:choose>
            <c:when test="${u.isAgent()}">Espace agent</c:when>
            <c:when test="${u.isAdmin()}">Administration</c:when>
            <c:otherwise>Espace client</c:otherwise>
          </c:choose> — Votre assurance en ligne, 24h/24
        </span>
      </div>
    </div>

    <div class="user-box">
      <div class="avatar ${fn:toLowerCase(u.role)}" aria-hidden="true">${fn:toUpperCase(fn:substring(u.firstName, 0, 1))}${fn:toUpperCase(fn:substring(u.lastName, 0, 1))}</div>
      <div class="stack-sm">
        <span class="user-name">Connecté : <strong><c:out value="${u.firstName} ${u.lastName}" /></strong></span>
        <span class="user-links">
          <a href="${ctx}/profile" class="${active == 'profile' ? 'active' : ''}">[Mon profil]</a>
          <form method="post" action="${ctx}/logout" class="logout-form">
            <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
            <button type="submit" class="link-button">[Déconnexion]</button>
          </form>
        </span>
      </div>
    </div>
  </header>

  <nav class="nav" aria-label="Navigation principale">
    <c:choose>
      <c:when test="${u.isAgent()}">
        <a href="${ctx}/agent/clients"    class="${active == 'clients'    ? 'active' : ''}">Clients</a>
        <a href="${ctx}/agent/contracts"  class="${active == 'contracts'  ? 'active' : ''}">Contrats</a>
        <a href="${ctx}/agent/claims"     class="${active == 'claims'     ? 'active' : ''}">Sinistres
          <c:if test="${pendingClaimCount > 0}"><span class="count">(${pendingClaimCount})</span></c:if></a>
        <a href="${ctx}/agent/guarantees" class="${active == 'guarantees' ? 'active' : ''}">Garanties</a>
        <a href="${ctx}/agent/payments"   class="${active == 'payments'   ? 'active' : ''}">Paiements</a>
        <a href="${ctx}/agent/stats"      class="${active == 'stats'      ? 'active' : ''}">Statistiques</a>
      </c:when>
      <c:when test="${u.isAdmin()}">
        <a href="${ctx}/admin/stats"     class="${active == 'stats'     ? 'active' : ''}">Statistiques</a>
        <a href="${ctx}/admin/users"     class="${active == 'users'     ? 'active' : ''}">Utilisateurs &amp; rôles</a>
        <a href="${ctx}/admin/types"     class="${active == 'types'     ? 'active' : ''}">Types d'assurance</a>
        <a href="${ctx}/admin/contracts" class="${active == 'contracts' ? 'active' : ''}">Tous les contrats</a>
        <a href="${ctx}/admin/claims"    class="${active == 'claims'    ? 'active' : ''}">Tous les sinistres</a>
        <a href="${ctx}/admin/payments"  class="${active == 'payments'  ? 'active' : ''}">Tous les paiements</a>
      </c:when>
      <c:otherwise>
        <a href="${ctx}/client/dashboard"  class="${active == 'dashboard'  ? 'active' : ''}">Tableau de bord</a>
        <a href="${ctx}/client/contracts"  class="${active == 'contracts'  ? 'active' : ''}">Mes contrats</a>
        <a href="${ctx}/client/guarantees" class="${active == 'guarantees' ? 'active' : ''}">Mes garanties</a>
        <a href="${ctx}/client/payments"   class="${active == 'payments'   ? 'active' : ''}">Paiements</a>
        <a href="${ctx}/client/claims"     class="${active == 'claims'     ? 'active' : ''}">Sinistres</a>
        <a href="${ctx}/client/history"    class="${active == 'history'    ? 'active' : ''}">Historique</a>
        <a href="${ctx}/client/assistant"  class="${active == 'assistant'  ? 'active' : ''}">Assistant IA</a>
      </c:otherwise>
    </c:choose>
  </nav>

  <aside class="leftcol" aria-label="Raccourcis">
    <div class="side-box">
      <div class="side-box-head">» Raccourcis</div>
      <ul class="side-links">
        <c:choose>
          <c:when test="${u.isAgent()}">
            <li><a href="${ctx}/agent/contracts/edit">Nouveau contrat</a></li>
            <li><a href="${ctx}/agent/claims?status=EN_ANALYSE">Sinistres en analyse</a></li>
            <li><a href="${ctx}/agent/clients">Rechercher un client</a></li>
            <li><a href="${ctx}/agent/payments">Enregistrer un paiement</a></li>
          </c:when>
          <c:when test="${u.isAdmin()}">
            <li><a href="${ctx}/admin/users">Gérer les utilisateurs</a></li>
            <li><a href="${ctx}/admin/types">Types d'assurance</a></li>
            <li><a href="${ctx}/admin/stats#indicators">Indicateurs de performance</a></li>
          </c:when>
          <c:otherwise>
            <li><a href="${ctx}/client/claims?new=1">Déclarer un sinistre</a></li>
            <li><a href="${ctx}/client/payments?filter=due">Mes échéances</a></li>
            <li><a href="${ctx}/client/history">Historique des demandes</a></li>
            <li><a href="${ctx}/profile">Mes informations</a></li>
          </c:otherwise>
        </c:choose>
      </ul>
    </div>
    <c:choose>
      <c:when test="${u.isAgent() and pendingClaimCount > 0}">
        <div class="side-note"><strong>${pendingClaimCount}</strong> sinistre(s) en attente de traitement.</div>
      </c:when>
      <c:when test="${not u.isAgent() and not u.isAdmin()}">
        <div class="side-note"><strong class="new">Nouveau !</strong> Déclarez vos sinistres en ligne et posez vos questions à l'assistant IA.</div>
      </c:when>
    </c:choose>
  </aside>
</div>
