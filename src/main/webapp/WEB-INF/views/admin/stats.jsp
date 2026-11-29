<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- StatsServlet — GET /admin/stats et GET /agent/stats (même vue)
     Attribut : stats StatsView
       clientCount        long
       contractsByStatus  Map<ContractStatus, Long>  (tous les statuts, 0 compris)
       claimsByStatus     Map<ClaimStatus, Long>     (tous les statuts, 0 compris)
       activePremiums     BigDecimal  somme des primes des contrats actifs
       paymentsReceived   BigDecimal  somme des paiements effectués
       indemnitiesPaid    BigDecimal  somme des indemnisations versées
       newClientCount     long        clients inscrits depuis 30 jours
       clientsByType      Map<String, Long>  clients ayant un contrat en cours, par type d'assurance
       averageProcessingDays BigDecimal  délai moyen déclaration -> indemnisation (null si aucun sinistre indemnisé)
       months             List<String>  mois ("2026-11") de l'axe commun des graphiques
       revenueByMonth     Map<String, BigDecimal>  ("2026-11" -> encaissements du mois, triés par mois)
       indemnitiesByMonth Map<String, BigDecimal>  indemnisations versées par mois
       contractsByMonth   Map<String, Long>        contrats qui commencent chaque mois
     Les indicateurs dérivés (totaux, maximums, ratio, taux d'acceptation…) sont des méthodes de StatsView :
     ${stats.contractTotal}, ${stats.acceptanceRate}… La JSP ne fait plus que les afficher.
     Mise en page « portail 2003 » : indicateurs en tableaux, graphiques et barres dans des blocs à bandeau bleu. --%>
<c:set var="title" value="Statistiques" />
<c:set var="isAdmin" value="${sessionScope.currentUser.isAdmin()}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="stats" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1>${isAdmin ? 'Tableau de bord global' : 'Statistiques'}</h1>
        <span class="small muted">${isAdmin ? 'Administration' : 'Espace agent'}</span>
      </header>

      <section class="block" aria-labelledby="h-cc">
        <h2 id="h-cc" class="block-title">Clients et contrats</h2>
        <div class="table-wrap">
          <table class="table kpi-table kpi-4">
            <thead><tr><th>Clients</th><th>Contrats actifs</th><th>Contrats expirés</th><th>Contrats résiliés</th></tr></thead>
            <tbody><tr>
              <td><b class="big"><fmt:formatNumber value="${stats.clientCount}" /></b><br><span class="xsmall muted">dont ${stats.newClientCount} nouveau(x) ces 30 derniers jours</span></td>
              <td><b class="big"><fmt:formatNumber value="${stats.activeContracts}" /></b><br><span class="xsmall muted">sur ${stats.contractTotal} contrats</span></td>
              <td><b class="big"><fmt:formatNumber value="${stats.expiredContracts}" /></b></td>
              <td><b class="big"><fmt:formatNumber value="${stats.terminatedContracts}" /></b></td>
            </tr></tbody>
          </table>
        </div>
      </section>

      <section class="block" aria-labelledby="h-fin">
        <h2 id="h-fin" class="block-title">Finances</h2>
        <div class="table-wrap">
          <table class="table kpi-table">
            <thead><tr><th>Paiements encaissés</th><th>Primes des contrats actifs</th><th>Indemnisations versées</th></tr></thead>
            <tbody><tr>
              <td><b class="big"><ui:amount value="${stats.paymentsReceived}" /></b></td>
              <td><b class="big"><ui:amount value="${stats.activePremiums}" /></b><br><span class="xsmall muted">par mois</span></td>
              <td><b class="big"><ui:amount value="${stats.indemnitiesPaid}" /></b></td>
            </tr></tbody>
          </table>
        </div>
      </section>

      <%-- Indicateurs de performance : réservés à l'admin (énoncé 2.1) --%>
      <c:if test="${isAdmin}">
        <section class="block" aria-labelledby="indicators">
          <h2 id="indicators" class="block-title">Indicateurs de performance</h2>
          <div class="table-wrap">
            <table class="table kpi-table kpi-4">
              <thead><tr><th>Ratio indemnisations / encaissements</th><th>Sinistres déclarés</th><th>Taux d'acceptation des sinistres</th><th>Délai moyen de traitement</th></tr></thead>
              <tbody><tr>
                <td><b class="big"><c:choose><c:when test="${not empty stats.lossRatio}"><fmt:formatNumber value="${stats.lossRatio}" type="percent" /></c:when><c:otherwise>—</c:otherwise></c:choose></b><br><span class="xsmall muted">Objectif &lt; 60 %</span></td>
                <td><b class="big"><fmt:formatNumber value="${stats.claimTotal}" /></b></td>
                <td><b class="big"><c:choose><c:when test="${not empty stats.acceptanceRate}"><fmt:formatNumber value="${stats.acceptanceRate}" type="percent" /></c:when><c:otherwise>—</c:otherwise></c:choose></b><br><span class="xsmall muted">sur les sinistres acceptés ou refusés</span></td>
                <td><b class="big"><c:choose><c:when test="${not empty stats.averageProcessingDays}"><fmt:formatNumber value="${stats.averageProcessingDays}" maxFractionDigits="1" /> j</c:when><c:otherwise>—</c:otherwise></c:choose></b><br><span class="xsmall muted">de la déclaration à l'indemnisation</span></td>
              </tr></tbody>
            </table>
          </div>
        </section>
      </c:if>

      <section class="block" aria-labelledby="h-rev">
        <h2 id="h-rev" class="block-title">Encaissements et indemnisations par mois</h2>
        <c:choose>
          <c:when test="${empty stats.months}"><p class="empty">Aucun paiement encaissé pour le moment.</p></c:when>
          <c:otherwise><div class="chart-box framed"><canvas id="chart-revenue" role="img" aria-label="Paiements encaissés par mois"></canvas></div></c:otherwise>
        </c:choose>
      </section>

      <section class="block" aria-labelledby="h-evo">
        <h2 id="h-evo" class="block-title">Évolution des contrats</h2>
        <c:choose>
          <c:when test="${empty stats.contractsByMonth}"><p class="empty">Aucun contrat commencé pour le moment.</p></c:when>
          <c:otherwise><div class="chart-box framed"><canvas id="chart-contracts" role="img" aria-label="Contrats qui commencent chaque mois"></canvas></div></c:otherwise>
        </c:choose>
      </section>

      <div class="row stretch">
        <section class="side-box col-half" aria-labelledby="h-statuts">
          <h2 id="h-statuts" class="side-box-head light">Contrats par statut</h2>
          <div class="side-box-body"><div class="chart-box"><canvas id="chart-statuses" role="img" aria-label="Répartition des contrats par statut"></canvas></div></div>
        </section>
        <section class="side-box col-half" aria-labelledby="h-type">
          <h2 id="h-type" class="side-box-head light">Clients par type d'assurance</h2>
          <div class="side-box-body">
            <table class="bar-table">
              <c:forEach items="${stats.clientsByType}" var="e">
                <tr><td><c:out value="${e.key}" /></td>
                  <td class="bar-cell"><div class="bar-fill" style="width: ${stats.maxClientsByType > 0 ? e.value * 100 / stats.maxClientsByType : 0}%"></div></td>
                  <td class="right strong">${e.value}</td></tr>
              </c:forEach>
            </table>
          </div>
        </section>
      </div>

      <section class="block" aria-labelledby="h-sin">
        <h2 id="h-sin" class="block-title">Sinistres par statut</h2>
        <table class="bar-table">
          <c:forEach items="${stats.claimsByStatus}" var="e">
            <tr><td><ui:status value="${e.key}" /></td>
              <td class="bar-cell"><div class="bar-fill" style="width: ${stats.maxClaimsByStatus > 0 ? e.value * 100 / stats.maxClaimsByStatus : 0}%"></div></td>
              <td class="right strong">${e.value}</td></tr>
          </c:forEach>
        </table>
      </section>
    </div>
  </main>
</div>

<%-- Données des graphiques, lues par stats.js : même axe "months" pour les trois séries (0 quand un mois n'a rien) --%>
<script type="application/json" id="stats-data">
{
  "months": [<c:forEach items="${stats.months}" var="m" varStatus="i">"${fn:substring(m, 5, 7)}/${fn:substring(m, 0, 4)}"${i.last ? '' : ','}</c:forEach>],
  "premiums": [<c:forEach items="${stats.months}" var="m" varStatus="i">${empty stats.revenueByMonth[m] ? 0 : stats.revenueByMonth[m]}${i.last ? '' : ','}</c:forEach>],
  "indemnities": [<c:forEach items="${stats.months}" var="m" varStatus="i">${empty stats.indemnitiesByMonth[m] ? 0 : stats.indemnitiesByMonth[m]}${i.last ? '' : ','}</c:forEach>],
  "contracts": [<c:forEach items="${stats.months}" var="m" varStatus="i">${empty stats.contractsByMonth[m] ? 0 : stats.contractsByMonth[m]}${i.last ? '' : ','}</c:forEach>],
  "statuses": {<c:forEach items="${stats.contractsByStatus}" var="e" varStatus="i">"${e.key}": ${e.value}${i.last ? '' : ','}</c:forEach>}
}
</script>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
<script src="${ctx}/js/app.js"></script>
<script src="${ctx}/js/stats.js"></script>
</body>
</html>
