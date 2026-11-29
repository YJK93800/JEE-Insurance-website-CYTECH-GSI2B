<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- ClientContractsServlet — GET /client/contracts?id=12 (404 si le contrat n'appartient pas au client connecté)
     Attributs : contract       Contract (number, insuranceType{name, description}, startDate, endDate, premium, status,
                                agent{firstName, lastName}, guarantees Set<Guarantee>{name, description, coverageLimit, deductible})
                 paymentSummary PaymentSummary (nextDue = prochaine échéance, peut être null)
                 lastPayment    Payment, dernier paiement effectué (peut être null)
                 openClaims     List<Claim>, sinistres en cours sur ce contrat
                 claimCount     int, nombre total de sinistres sur ce contrat
     Mise en page « portail 2003 » : blocs à titre en bandeau bleu (.block-title), infos en tableau libellé / valeur. --%>
<c:set var="title" value="Contrat ${contract.number}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="contracts" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <span class="small"><a href="${ctx}/client/contracts">Mes contrats</a> » <strong><c:out value="${contract.number}" /></strong></span>
        <h1><c:out value="${contract.insuranceType.name}" /> <span class="title-status">[<ui:status value="${contract.status}" label="${contract.status.label}" />]</span></h1>
        <span class="small muted">Contrat n° <c:out value="${contract.number}" /></span>
      </header>

      <c:if test="${contract.status == 'ACTIF'}">
        <div class="inline">
          <a class="btn btn-primary" href="${ctx}/client/claims?new=1&amp;contractId=${contract.id}">» Déclarer un sinistre sur ce contrat</a>
        </div>
      </c:if>

      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <section class="block" aria-labelledby="h-info">
        <h2 id="h-info" class="block-title">Informations du contrat</h2>
        <table class="table info-table">
          <tbody>
            <tr><th scope="row">N° de contrat</th><td><c:out value="${contract.number}" /></td></tr>
            <tr><th scope="row">Type d'assurance</th><td><c:out value="${contract.insuranceType.name}" /></td></tr>
            <tr><th scope="row">Statut</th><td><ui:status value="${contract.status}" label="${contract.status.label}" /></td></tr>
            <tr><th scope="row">Période</th><td>du <ui:date value="${contract.startDate}" /> au <ui:date value="${contract.endDate}" /></td></tr>
            <tr><th scope="row">Prime mensuelle</th><td class="strong"><ui:amount value="${contract.premium}" /></td></tr>
            <c:if test="${not empty contract.agent}">
              <tr><th scope="row">Votre agent</th><td><c:out value="${contract.agent.firstName} ${contract.agent.lastName}" /></td></tr>
            </c:if>
            <c:if test="${not empty contract.insuranceType.description}">
              <tr><th scope="row">Description</th><td><c:out value="${contract.insuranceType.description}" /></td></tr>
            </c:if>
          </tbody>
        </table>
      </section>

      <section class="block" aria-labelledby="h-gar">
        <h2 id="h-gar" class="block-title">Garanties incluses (${fn:length(contract.guarantees)})</h2>
        <c:choose>
          <c:when test="${empty contract.guarantees}"><p class="empty">Aucune garantie sur ce contrat.</p></c:when>
          <c:otherwise>
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Garantie</th><th>Description</th><th class="right">Plafond</th><th class="right">Franchise</th></tr></thead>
                <tbody>
                  <c:forEach items="${contract.guarantees}" var="g">
                    <tr>
                      <td class="strong"><c:out value="${g.name}" /></td>
                      <td><c:out value="${g.description}" /></td>
                      <td class="right"><c:choose><c:when test="${not empty g.coverageLimit}"><ui:amount value="${g.coverageLimit}" /></c:when><c:otherwise>Sans plafond</c:otherwise></c:choose></td>
                      <td class="right"><c:choose><c:when test="${not empty g.deductible}"><ui:amount value="${g.deductible}" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
            <p class="xsmall muted">Le plafond est le montant maximum remboursé par sinistre ; la franchise reste à votre charge.</p>
          </c:otherwise>
        </c:choose>
      </section>

      <div class="row stretch">
        <section class="side-box col-half" aria-labelledby="h-pay">
          <h2 id="h-pay" class="side-box-head light">Paiements de ce contrat</h2>
          <div class="side-box-body">
            <c:choose>
              <c:when test="${not empty paymentSummary.nextDue}">Prochaine échéance : <strong><ui:date value="${paymentSummary.nextDue.dueDate}" /></strong> — <ui:amount value="${paymentSummary.nextDue.amount}" /></c:when>
              <c:otherwise><span class="muted">Aucune échéance à venir.</span></c:otherwise>
            </c:choose><br>
            <c:if test="${not empty lastPayment}">Dernier paiement : <ui:date value="${lastPayment.paymentDate}" /> — <ui:status value="${lastPayment.status}" label="${lastPayment.status.label}" /><br></c:if>
            <c:if test="${paymentSummary.lateCount > 0}"><span class="badge badge-en_retard">${paymentSummary.lateCount} paiement(s) en retard</span><br></c:if>
            <a href="${ctx}/client/payments?contractId=${contract.id}">» Voir tous les paiements</a>
          </div>
        </section>
        <section class="side-box col-half" aria-labelledby="h-cl">
          <h2 id="h-cl" class="side-box-head light">Sinistres sur ce contrat</h2>
          <div class="side-box-body">
            <c:choose>
              <c:when test="${empty openClaims}">Aucun sinistre en cours.<br></c:when>
              <c:otherwise>
                <c:forEach items="${openClaims}" var="cl">
                  <a href="${ctx}/client/claims?id=${cl.id}"><c:out value="${cl.number}" /></a> — <ui:claimType value="${cl.type}" /> — <ui:status value="${cl.status}" /><br>
                </c:forEach>
              </c:otherwise>
            </c:choose>
            <c:if test="${claimCount > fn:length(openClaims)}"><span class="muted">${claimCount - fn:length(openClaims)} sinistre(s) clôturé(s)</span><br></c:if>
            <a href="${ctx}/client/claims">» Voir mes sinistres</a>
          </div>
        </section>
      </div>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
