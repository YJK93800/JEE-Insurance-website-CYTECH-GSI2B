<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- ClientGuaranteesServlet — GET /client/guarantees
     Attributs : contracts List<Contract> (contrats ACTIF, SUSPENDU et EN_ATTENTE du client, avec insuranceType et guarantees chargés)
     Mise en page « portail 2003 » : un bloc à titre en bandeau bleu par contrat. --%>
<c:set var="title" value="Mes garanties" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="guarantees" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1>Mes garanties</h1>
        <span class="small muted">Garanties de vos contrats actifs, suspendus ou en attente</span>
      </header>

      <c:forEach items="${contracts}" var="ct">
        <section class="block" aria-label="Garanties du contrat ${fn:escapeXml(ct.number)}">
          <h2 class="block-title"><c:out value="${ct.insuranceType.name}" /> — <a href="${ctx}/client/contracts?id=${ct.id}"><c:out value="${ct.number}" /></a>
            <span class="block-title-note">[<c:out value="${ct.status.label}" />]</span></h2>
          <div class="table-wrap">
            <table class="table">
              <thead><tr><th>Garantie</th><th>Ce qui est couvert</th><th class="right">Plafond</th><th class="right">Franchise</th></tr></thead>
              <tbody>
                <c:forEach items="${ct.guarantees}" var="g">
                  <tr>
                    <td class="strong"><c:out value="${g.name}" /></td>
                    <td><c:out value="${g.description}" /></td>
                    <td class="right"><c:choose><c:when test="${not empty g.coverageLimit}"><ui:amount value="${g.coverageLimit}" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                    <td class="right"><c:choose><c:when test="${not empty g.deductible}"><ui:amount value="${g.deductible}" /></c:when><c:otherwise>Aucune</c:otherwise></c:choose></td>
                  </tr>
                </c:forEach>
                <c:if test="${empty ct.guarantees}"><tr><td colspan="4" class="empty">Aucune garantie sur ce contrat.</td></tr></c:if>
              </tbody>
            </table>
          </div>
        </section>
      </c:forEach>

      <c:choose>
        <c:when test="${empty contracts}"><p class="empty">Aucune garantie : vous n'avez pas de contrat en cours.</p></c:when>
        <c:otherwise><p class="xsmall muted">Le plafond est le montant maximum remboursé par sinistre ; la franchise reste à votre charge.</p></c:otherwise>
      </c:choose>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
