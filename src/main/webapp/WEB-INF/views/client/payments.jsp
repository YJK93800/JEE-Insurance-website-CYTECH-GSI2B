<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- ClientPaymentsServlet — GET /client/payments[?filter=paid|pending|due][&contractId=12]
     Attributs : payments   List<Payment> de l'onglet (contrat chargé)
                 summary    PaymentSummary (tous les paiements visibles, avant l'onglet)
                 filters    PaymentFilter[] (onglets : param, label)   filter PaymentFilter sélectionné
                 contractId Long ou null (paiements d'un seul contrat)
     Mise en page « portail 2003 » : résumé en tableau, filtres en liens séparés par |. --%>
<c:set var="title" value="Paiements" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="payments" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <c:if test="${not empty contractId}"><span class="small"><a href="${ctx}/client/contracts">Mes contrats</a> » <a href="${ctx}/client/contracts?id=${contractId}">Contrat</a> » <strong>Paiements</strong></span></c:if>
        <h1>Paiements<c:if test="${not empty contractId and not empty payments}"> · <c:out value="${payments[0].contract.number}" /></c:if></h1>
        <span class="small muted">Espace client</span>
      </header>

      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <section class="block" aria-labelledby="h-resume">
        <h2 id="h-resume" class="block-title">Résumé</h2>
        <div class="table-wrap">
          <table class="table kpi-table">
            <thead><tr><th>Total payé</th><th>À régler</th><th>Prochaine échéance</th></tr></thead>
            <tbody>
              <tr>
                <td><b class="big"><ui:amount value="${summary.totalPaid}" /></b></td>
                <td><b class="big"><ui:amount value="${summary.totalDue}" /></b><br>
                  <c:choose>
                    <c:when test="${summary.lateCount > 1}"><span class="badge badge-en_retard">${summary.lateCount} échéances en retard</span></c:when>
                    <c:when test="${summary.lateCount == 1}"><span class="badge badge-en_retard">1 échéance en retard</span></c:when>
                    <c:otherwise><span class="xsmall muted">Aucun retard</span></c:otherwise>
                  </c:choose></td>
                <td>
                  <c:choose>
                    <c:when test="${empty summary.nextDue}"><b class="big">—</b></c:when>
                    <c:otherwise><b class="big"><ui:date value="${summary.nextDue.dueDate}" /></b><br>
                      <span class="xsmall muted"><ui:amount value="${summary.nextDue.amount}" /> · <c:out value="${summary.nextDue.contract.number}" /></span></c:otherwise>
                  </c:choose></td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <nav class="filters" aria-label="Filtrer les paiements">
        <span>Afficher :</span>
        <c:forEach items="${filters}" var="f">
          <c:url var="tabUrl" value="/client/payments"><c:param name="filter" value="${f.param}" />
            <c:if test="${not empty contractId}"><c:param name="contractId" value="${contractId}" /></c:if></c:url>
          <a href="${fn:escapeXml(tabUrl)}" class="${filter == f ? 'active' : ''}"><c:out value="${f.label}" /></a>
        </c:forEach>
      </nav>

      <c:set var="paymentList" value="${payments}" />
      <%@ include file="/WEB-INF/views/client/payments-table.jspf" %>

      <c:if test="${summary.lateCount > 0}">
        <div class="alert alert-warn"><span>Les échéances en retard sont à régler auprès de votre agent.</span></div>
      </c:if>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
