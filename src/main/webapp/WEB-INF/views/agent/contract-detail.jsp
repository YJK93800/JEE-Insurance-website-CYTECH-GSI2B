<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- AgentContractsServlet — GET /agent/contracts?id=12 (agent, avec les actions)
                           GET /admin/contracts?id=12 (admin, consultation seule)
     Attributs : contract  Contract (client, insuranceType, agent, guarantees, previousContract chargés)
                 renewal   Contract issu du renouvellement de celui-ci, ou null --%>
<c:set var="title" value="Contrat ${contract.number}" />
<c:set var="isAgent" value="${sessionScope.currentUser.isAgent()}" />
<c:set var="base" value="${isAgent ? '/agent/contracts' : '/admin/contracts'}" />
<c:set var="s" value="${contract.status}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="contracts" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <span class="small"><a href="${ctx}${base}">Contrats</a> » <strong><c:out value="${contract.number}" /></strong></span>
        <h1>Contrat <c:out value="${contract.number}" /> <span class="title-status">[<ui:status value="${s}" label="${s.label}" />]</span></h1>
        <span class="small muted"><c:out value="${contract.insuranceType.name}" /> — <c:out value="${contract.client.firstName} ${contract.client.lastName}" /></span>
      </header>

      <%-- Mêmes actions et mêmes règles que dans la liste (vérifiées à nouveau par ContractService) --%>
      <c:if test="${isAgent}">
        <div class="inline actions-bar">
          <c:if test="${s.inForce}">
            <a class="btn" href="${ctx}/agent/contracts/edit?id=${contract.id}">Modifier</a>
          </c:if>
          <c:if test="${s.activatable}">
            <form method="post" action="${ctx}/agent/contracts/action"><%@ include file="/WEB-INF/views/common/csrf.jspf" %><input type="hidden" name="contractId" value="${contract.id}"><input type="hidden" name="action" value="activate"><button class="btn btn-primary" type="submit">Activer</button></form>
          </c:if>
          <c:if test="${s.suspendable}">
            <form method="post" action="${ctx}/agent/contracts/action"><%@ include file="/WEB-INF/views/common/csrf.jspf" %><input type="hidden" name="contractId" value="${contract.id}"><input type="hidden" name="action" value="suspend"><button class="btn" type="submit">Suspendre</button></form>
          </c:if>
          <c:if test="${s.renewable and empty renewal}">
            <form method="post" action="${ctx}/agent/contracts/action" data-confirm="Créer le contrat de renouvellement de ${fn:escapeXml(contract.number)} ?" data-confirm-ok="Renouveler"><%@ include file="/WEB-INF/views/common/csrf.jspf" %><input type="hidden" name="contractId" value="${contract.id}"><input type="hidden" name="action" value="renew"><button class="btn" type="submit">Renouveler</button></form>
          </c:if>
          <c:if test="${s.inForce}">
            <a class="btn btn-danger" href="${ctx}/agent/contracts/terminate?id=${contract.id}">Résilier</a>
          </c:if>
        </div>
      </c:if>
      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <section class="block" aria-labelledby="h-info">
        <h2 id="h-info" class="block-title">Informations du contrat</h2>
        <table class="table info-table">
          <tbody>
            <tr><th scope="row">Type d'assurance</th><td><c:out value="${contract.insuranceType.name}" /> <span class="xsmall muted">(prix de base : <ui:amount value="${contract.insuranceType.basePrice}" />)</span></td></tr>
            <tr><th scope="row">Période</th><td>du <ui:date value="${contract.startDate}" /> au <ui:date value="${contract.endDate}" /></td></tr>
            <tr><th scope="row">Prime mensuelle</th><td class="strong"><ui:amount value="${contract.premium}" /></td></tr>
            <tr><th scope="row">Statut</th><td><ui:status value="${s}" label="${s.label}" /></td></tr>
            <c:if test="${not empty contract.agent}">
              <tr><th scope="row">Agent gestionnaire</th><td><c:out value="${contract.agent.firstName} ${contract.agent.lastName}" /></td></tr>
            </c:if>
          </tbody>
        </table>
      </section>

      <section class="block" aria-labelledby="h-gar">
        <h2 id="h-gar" class="block-title">Garanties souscrites (${fn:length(contract.guarantees)})</h2>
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
                      <td class="right"><c:choose><c:when test="${not empty g.coverageLimit}"><ui:amount value="${g.coverageLimit}" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                      <td class="right"><c:choose><c:when test="${not empty g.deductible}"><ui:amount value="${g.deductible}" /></c:when><c:otherwise>Aucune</c:otherwise></c:choose></td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </section>

      <div class="row stretch">
        <section class="side-box col-third" aria-labelledby="h-client">
          <h2 id="h-client" class="side-box-head light">Client</h2>
          <div class="side-box-body">
            <strong><c:out value="${contract.client.firstName} ${contract.client.lastName}" /></strong><br>
            <c:out value="${contract.client.email}" /><br>
            <c:if test="${not empty contract.client.phone}"><c:out value="${contract.client.phone}" /><br></c:if>
            <c:if test="${isAgent}"><a href="${ctx}/agent/clients?id=${contract.client.id}">» Fiche client</a></c:if>
          </div>
        </section>
        <section class="side-box col-third" aria-labelledby="h-pay">
          <h2 id="h-pay" class="side-box-head light">Paiements</h2>
          <div class="side-box-body">
            Une échéance par mois de la période.<br>
            <a href="${ctx}${isAgent ? '/agent/payments' : '/admin/payments'}?contractId=${contract.id}">» Voir l'échéancier de ce contrat</a>
          </div>
        </section>
        <section class="side-box col-third" aria-labelledby="h-hist">
          <h2 id="h-hist" class="side-box-head light">Historique</h2>
          <div class="side-box-body">
            <c:if test="${not empty contract.previousContract}">
              Renouvelle : <a href="${ctx}${base}?id=${contract.previousContract.id}"><c:out value="${contract.previousContract.number}" /></a><br>
            </c:if>
            <c:if test="${not empty renewal}">
              Renouvelé par : <a href="${ctx}${base}?id=${renewal.id}"><c:out value="${renewal.number}" /></a><br>
            </c:if>
            <c:if test="${s == 'RESILIE'}">
              Résilié le <ui:date value="${contract.terminationDate}" /><br>
              <span class="muted">Motif :</span> <c:out value="${contract.terminationReason}" /><br>
            </c:if>
            <c:if test="${empty contract.previousContract and empty renewal and s != 'RESILIE'}">
              <span class="muted">Contrat d'origine, ni renouvelé ni résilié.</span>
            </c:if>
          </div>
        </section>
      </div>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
