<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- AgentClientsServlet — GET /agent/clients?q=texte[&id=5]
     Attributs : clients   List<ClientSummary>{id, firstName, lastName, email, phone, createdAt, contractCount}
                 selection ClientDetail (null sans ?id=) {id, firstName, lastName, email, phone, address,
                           contracts List<Contract>, claims List<Claim>}
     POST /agent/clients  action=name, id, firstName, lastName, q -> UserService.updateName
                 errors Map<String,String> en cas d'échec (clés : firstName, lastName, user, action)
     Accessible à l'agent et à l'admin ; seul l'agent voit le bouton « Nouveau contrat » (CONTRACT_WRITE).
     Mise en page « portail 2003 » : une colonne, la fiche du client sélectionné sous le tableau. --%>
<c:set var="title" value="Clients" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="clients" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1>Clients</h1>
        <span class="small muted">Espace agent — ${fn:length(clients)} client(s) trouvé(s)</span>
      </header>
      <form class="search search-box" method="get" action="${ctx}/agent/clients" role="search">
        <label class="field">Rechercher :
          <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="Nom, e-mail, téléphone…">
        </label>
        <button class="btn btn-primary" type="submit">Rechercher</button>
      </form>
      <%@ include file="/WEB-INF/views/common/flash.jspf" %>
      <c:if test="${not empty errors.action or not empty errors.user}">
        <div class="alert alert-error" role="alert"><span><c:out value="${errors.action} ${errors.user}" /></span></div>
      </c:if>

      <c:choose>
        <c:when test="${empty clients}"><p class="empty">Aucun client trouvé.</p></c:when>
        <c:otherwise>
          <div class="table-wrap">
            <table class="table" aria-label="Liste des clients">
              <thead><tr><th>Client</th><th>E-mail</th><th>Téléphone</th><th>Inscrit le</th><th class="right">Contrats</th></tr></thead>
              <tbody>
                <c:forEach items="${clients}" var="cl">
                  <c:url var="linkClient" value="/agent/clients"><c:param name="q" value="${param.q}" /><c:param name="id" value="${cl.id}" /></c:url>
                  <tr class="${selection.id == cl.id ? 'selected' : ''}">
                    <td><a href="${linkClient}"><c:out value="${cl.firstName} ${cl.lastName}" /></a></td>
                    <td><c:out value="${cl.email}" /></td>
                    <td><c:out value="${empty cl.phone ? '—' : cl.phone}" /></td>
                    <td><ui:date value="${cl.createdAt}" /></td>
                    <td class="right strong">${cl.contractCount}</td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </div>
        </c:otherwise>
      </c:choose>

      <c:if test="${not empty selection}">
        <section class="block" aria-labelledby="h-cl">
          <h2 id="h-cl" class="block-title">Fiche client : <c:out value="${selection.firstName} ${selection.lastName}" /></h2>
          <table class="table info-table">
            <tbody>
              <tr><th scope="row">E-mail</th><td><c:out value="${selection.email}" /></td></tr>
              <tr><th scope="row">Téléphone</th><td><c:out value="${empty selection.phone ? '—' : selection.phone}" /></td></tr>
              <tr><th scope="row">Adresse</th><td><c:out value="${empty selection.address ? '—' : selection.address}" /></td></tr>
            </tbody>
          </table>
          <div class="row stretch">
            <section class="side-box col-half" aria-labelledby="h-cl-ct">
              <h3 id="h-cl-ct" class="side-box-head light">Contrats (${fn:length(selection.contracts)})</h3>
              <div class="side-box-body">
                <c:forEach items="${selection.contracts}" var="ct">
                  <a href="${ctx}/agent/contracts?id=${ct.id}"><c:out value="${ct.number}" /></a> · <c:out value="${ct.insuranceType.name}" /> — <ui:status value="${ct.status}" /><br>
                </c:forEach>
                <c:if test="${empty selection.contracts}"><span class="muted">Aucun contrat.</span></c:if>
              </div>
            </section>
            <section class="side-box col-half" aria-labelledby="h-cl-sn">
              <h3 id="h-cl-sn" class="side-box-head light">Sinistres (${fn:length(selection.claims)})</h3>
              <div class="side-box-body">
                <c:forEach items="${selection.claims}" var="clm">
                  <a href="${ctx}/agent/claims?id=${clm.id}"><c:out value="${clm.number}" /></a> — <ui:status value="${clm.status}" /><br>
                </c:forEach>
                <c:if test="${empty selection.claims}"><span class="muted">Aucun sinistre.</span></c:if>
              </div>
            </section>
          </div>
          <div class="inline">
            <c:if test="${sessionScope.currentUser.isAgent()}">
              <a class="btn btn-primary" href="${ctx}/agent/contracts/edit?clientId=${selection.id}">» Nouveau contrat pour ce client</a>
            </c:if>
          </div>
          <%-- Correction du nom : POST /agent/clients (action=name). Ouvert d'office s'il y a une erreur. --%>
          <details ${not empty errors.firstName or not empty errors.lastName ? 'open' : ''}>
            <summary class="small">Corriger le nom</summary>
            <form class="form" method="post" action="${ctx}/agent/clients" novalidate data-validate>
              <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
              <input type="hidden" name="action" value="name">
              <input type="hidden" name="id" value="${selection.id}">
              <input type="hidden" name="q" value="${fn:escapeXml(param.q)}">
              <fieldset class="form-grid shaded">
                <legend>Nom et prénom du client</legend>
                <ui:field name="firstName" label="Prénom :" required="true" extra="maxlength='80'"
                          value="${not empty param.firstName ? param.firstName : selection.firstName}" />
                <ui:field name="lastName" label="Nom :" required="true" extra="maxlength='80'"
                          value="${not empty param.lastName ? param.lastName : selection.lastName}" />
                <div class="right"><button type="submit" class="btn btn-primary">Enregistrer</button></div>
              </fieldset>
            </form>
          </details>
        </section>
      </c:if>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
