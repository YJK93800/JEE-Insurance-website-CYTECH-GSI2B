<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- GET /client/dashboard — ClientDashboardServlet
     Attribut attendu : dashboard (record ClientDashboard, lu directement par l'EL : ${dashboard.lastClaim}…)
       recentContracts      List<Contract>  (les 3 plus récents, avec insuranceType et guarantees chargés)
       contractCount        int             activeContractCount int   pendingContractCount int
       totalPremiums        BigDecimal      somme des primes mensuelles des contrats actifs
       openClaimCount       int             lastClaim   Claim (peut être null, avec contract.insuranceType chargé)
       nextPayment          Payment         (peut être null, avec contract.insuranceType chargé)
       recentPayments       List<Payment>   (les 5 plus récents)
     Mise en page « portail 2003 » : une seule colonne, chaque bloc a un titre en bandeau bleu (.block-title). --%>
<c:set var="title" value="Tableau de bord" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="dashboard" /></jsp:include>

  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1>Bonjour <c:out value="${sessionScope.currentUser.firstName}" /></h1>
        <span class="small muted">Espace client</span>
      </header>

      <div class="inline">
        <a class="btn btn-primary" href="${ctx}/client/claims?new=1">» Déclarer un sinistre</a>
        <a class="btn" href="${ctx}/client/assistant">Poser une question</a>
      </div>

      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <c:if test="${not empty dashboard.nextPayment}">
        <div class="alert alert-warn" role="status">
          <span><strong>Échéance le <ui:date value="${dashboard.nextPayment.dueDate}" /></strong>
            · <c:out value="${dashboard.nextPayment.contract.insuranceType.name}" /> <c:out value="${dashboard.nextPayment.contract.number}" />
            · <ui:amount value="${dashboard.nextPayment.amount}" />
            — <a href="${ctx}/client/payments?filter=due">Voir l'échéancier</a></span>
        </div>
      </c:if>

      <section class="block" aria-labelledby="h-resume">
        <h2 id="h-resume" class="block-title">Résumé</h2>
        <div class="table-wrap">
          <table class="table kpi-table">
            <thead><tr><th>Contrats actifs</th><th>Sinistres en cours</th><th>Total des primes / mois</th></tr></thead>
            <tbody>
              <tr>
                <td><b class="big">${dashboard.activeContractCount}</b> / ${dashboard.contractCount}<br>
                  <span class="xsmall muted">${dashboard.pendingContractCount} contrat(s) en attente de validation</span></td>
                <td><b class="big">${dashboard.openClaimCount}</b><br>
                  <span class="xsmall">
                    <c:choose>
                      <c:when test="${not empty dashboard.lastClaim}"><c:out value="${dashboard.lastClaim.number}" /> · <ui:status value="${dashboard.lastClaim.status}" /></c:when>
                      <c:otherwise><span class="muted">Aucun sinistre déclaré</span></c:otherwise>
                    </c:choose>
                  </span></td>
                <td><b class="big"><ui:amount value="${dashboard.totalPremiums}" /></b><br>
                  <span class="xsmall muted">Contrats actifs uniquement</span></td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="block" aria-labelledby="h-contrats">
        <h2 id="h-contrats" class="block-title">Mes contrats</h2>
        <c:choose>
          <c:when test="${empty dashboard.recentContracts}">
            <p class="empty">Vous n'avez pas encore de contrat. Votre agent pourra vous en proposer un.</p>
          </c:when>
          <c:otherwise>
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Type</th><th>N° contrat</th><th>Période</th><th>Garanties</th><th class="right">Prime/mois</th><th>Statut</th></tr></thead>
                <tbody>
                  <c:forEach items="${dashboard.recentContracts}" var="ct">
                    <tr>
                      <td><a href="${ctx}/client/contracts?id=${ct.id}"><c:out value="${ct.insuranceType.name}" /></a></td>
                      <td><c:out value="${ct.number}" /></td>
                      <td><ui:date value="${ct.startDate}" /> → <ui:date value="${ct.endDate}" /></td>
                      <td><c:forEach items="${ct.guarantees}" var="g" varStatus="gi"><c:out value="${g.name}" />${gi.last ? '' : ', '}</c:forEach></td>
                      <td class="right"><ui:amount value="${ct.premium}" /></td>
                      <td><ui:status value="${ct.status}" /></td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
        <div class="more"><a href="${ctx}/client/contracts">» Tous mes contrats</a></div>
      </section>

      <c:if test="${not empty dashboard.lastClaim}">
        <section class="block" aria-labelledby="h-suivi">
          <h2 id="h-suivi" class="block-title">Suivi de mon sinistre</h2>
          <p class="small"><strong><c:out value="${dashboard.lastClaim.number}" /></strong> — <ui:claimType value="${dashboard.lastClaim.type}" /> — <c:out value="${dashboard.lastClaim.contract.insuranceType.name}" /></p>
          <c:set var="claim" value="${dashboard.lastClaim}" />
          <%@ include file="/WEB-INF/views/common/claim-timeline.jspf" %>
          <div class="more"><a href="${ctx}/client/claims?id=${dashboard.lastClaim.id}">» Voir le détail et les échanges</a></div>
        </section>
      </c:if>

      <section class="block" aria-labelledby="h-paiements">
        <h2 id="h-paiements" class="block-title">Derniers paiements</h2>
        <c:set var="paymentList" value="${dashboard.recentPayments}" />
        <%@ include file="/WEB-INF/views/client/payments-table.jspf" %>
        <div class="more"><a href="${ctx}/client/payments">» Historique complet</a></div>
      </section>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
