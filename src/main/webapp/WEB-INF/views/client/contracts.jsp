<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- ClientContractsServlet — GET /client/contracts[?status=ACTIF]
     Attributs : contracts      List<Contract> du client connecté, filtrée par statut
                                (client, insuranceType et agent chargés ; les garanties ne sont chargées que sur le détail)
                 statuses       ContractStatus[] (filtres)   selectedStatus ContractStatus ou null (Tous)
                 totalCount     nombre total de contrats du client
     Mise en page « portail 2003 » : filtres en liens séparés par |, contrats en tableau. --%>
<c:set var="title" value="Mes contrats" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="contracts" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1>Mes contrats</h1>
        <span class="small muted">Espace client — ${totalCount} contrat(s)</span>
      </header>

      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <c:if test="${totalCount > 0}">
        <nav class="filters" aria-label="Filtrer par statut">
          <span>Afficher :</span>
          <a href="${ctx}/client/contracts" class="${empty selectedStatus ? 'active' : ''}">Tous (${totalCount})</a>
          <c:forEach items="${statuses}" var="st">
            <a href="${ctx}/client/contracts?status=${st}" class="${selectedStatus == st ? 'active' : ''}"><c:out value="${st.label}" /></a>
          </c:forEach>
        </nav>
      </c:if>

      <c:choose>
        <c:when test="${empty contracts}">
          <p class="empty">
            <c:choose>
              <c:when test="${totalCount == 0}">Vous n'avez aucun contrat.</c:when>
              <c:otherwise>Aucun contrat « <c:out value="${selectedStatus.label}" /> ».</c:otherwise>
            </c:choose>
          </p>
        </c:when>
        <c:otherwise>
          <div class="table-wrap">
            <table class="table">
              <thead><tr><th>Type</th><th>N° contrat</th><th>Période</th><th class="right">Prime/mois</th><th>Statut</th><th>Actions</th></tr></thead>
              <tbody>
                <c:forEach items="${contracts}" var="ct">
                  <tr>
                    <td><a href="${ctx}/client/contracts?id=${ct.id}"><c:out value="${ct.insuranceType.name}" /></a></td>
                    <td><c:out value="${ct.number}" /></td>
                    <td>du <ui:date value="${ct.startDate}" /> au <ui:date value="${ct.endDate}" /></td>
                    <td class="right"><ui:amount value="${ct.premium}" /></td>
                    <td><ui:status value="${ct.status}" label="${ct.status.label}" /></td>
                    <td class="links">
                      <a href="${ctx}/client/contracts?id=${ct.id}">[Détail]</a>
                      <a href="${ctx}/client/payments?contractId=${ct.id}">[Paiements]</a>
                      <c:if test="${ct.status == 'ACTIF'}"><a href="${ctx}/client/claims?new=1&amp;contractId=${ct.id}">[Déclarer un sinistre]</a></c:if>
                    </td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </div>
          <p class="xsmall muted">Un contrat « en attente » doit encore être validé par votre agent.</p>
        </c:otherwise>
      </c:choose>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
