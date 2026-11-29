<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- ClientClaimsServlet — GET /client/claims?id=93 (404 si le sinistre n'appartient pas au client connecté)
     Attributs : claim Claim (number, claimDate, declaredAt, type, description, estimatedAmount,
                 indemnifiedAmount, indemnificationDate, status, contract{number}, agent{firstName, lastName})
                 history List<ClaimHistory> (changements de statut, du plus ancien au plus récent)
                 attachments List<ClaimAttachment> ; errors.attachments si l'ajout de pièces a échoué
     POST /client/claims  action=attachments, id, attachments (fichiers) : tant que DECLARE ou EN_ANALYSE, 5 pièces max
     Mise en page « portail 2003 » : une colonne, blocs à titre en bandeau bleu, déclaration en tableau libellé / valeur. --%>
<c:set var="title" value="Sinistre ${claim.number}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="claims" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <span class="small"><a href="${ctx}/client/claims">Mes sinistres</a> » <strong><c:out value="${claim.number}" /></strong></span>
        <h1>Sinistre <c:out value="${claim.number}" /> <span class="title-status">[<ui:status value="${claim.status}" />]</span></h1>
        <span class="small muted"><ui:claimType value="${claim.type}" /> — contrat <c:out value="${claim.contract.number}" /></span>
      </header>

      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <section class="block" aria-labelledby="h-suivi">
        <h2 id="h-suivi" class="block-title">Avancement</h2>
        <%@ include file="/WEB-INF/views/common/claim-timeline.jspf" %>
      </section>

      <section class="block" aria-labelledby="h-desc">
        <h2 id="h-desc" class="block-title">Déclaration</h2>
        <table class="table info-table">
          <tbody>
            <tr><th scope="row">Date du sinistre</th><td><ui:date value="${claim.claimDate}" /></td></tr>
            <tr><th scope="row">Déclaré le</th><td><ui:date value="${claim.declaredAt}" /></td></tr>
            <tr><th scope="row">Montant estimé</th><td class="strong"><ui:amount value="${claim.estimatedAmount}" /></td></tr>
            <tr><th scope="row">Indemnisation</th><td>
              <c:choose>
                <c:when test="${not empty claim.indemnifiedAmount}"><strong><ui:amount value="${claim.indemnifiedAmount}" /></strong>
                  <c:if test="${not empty claim.indemnificationDate}"> le <ui:date value="${claim.indemnificationDate}" /></c:if></c:when>
                <c:otherwise>—</c:otherwise>
              </c:choose></td></tr>
            <c:if test="${not empty claim.agent}">
              <tr><th scope="row">Agent en charge</th><td><c:out value="${claim.agent.firstName} ${claim.agent.lastName}" /></td></tr>
            </c:if>
            <tr><th scope="row">Description</th><td><i>« <c:out value="${claim.description}" /> »</i></td></tr>
          </tbody>
        </table>
      </section>

      <section class="block" id="attachments" aria-labelledby="h-att">
        <h2 id="h-att" class="block-title">Pièces justificatives (${fn:length(attachments)} / 5)</h2>
        <c:set var="attachmentUrl" value="${ctx}/client/claims?attachment=" />
        <%@ include file="/WEB-INF/views/common/claim-attachments.jspf" %>
        <c:set var="remaining" value="${5 - fn:length(attachments)}" />
        <c:choose>
          <c:when test="${claim.status.underReview and remaining gt 0}">
            <form class="form upload-box" method="post" action="${ctx}/client/claims" enctype="multipart/form-data" novalidate data-validate>
              <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
              <input type="hidden" name="id" value="${claim.id}">
              <input type="hidden" name="action" value="attachments">
              <label class="field ${not empty errors.attachments ? 'has-error' : ''}">Ajouter des pièces :
                <input type="file" name="attachments" multiple required
                       accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                       data-max-size="5242880" data-max-files="${remaining}"
                       <c:if test="${not empty errors.attachments}">aria-invalid="true" aria-describedby="e-attachments"</c:if>>
                <c:choose>
                  <c:when test="${not empty errors.attachments}"><span class="field-error" id="e-attachments"><c:out value="${errors.attachments}" /></span></c:when>
                  <c:otherwise><span class="field-help">PDF, JPG ou PNG — 5 Mo maximum par fichier — encore ${remaining} fichier(s) possible(s)</span></c:otherwise>
                </c:choose>
              </label>
              <div><button type="submit" class="btn btn-primary">Envoyer</button></div>
            </form>
          </c:when>
          <c:when test="${claim.status.underReview}">
            <p class="xsmall muted">Vous avez atteint le maximum de 5 pièces pour ce sinistre.</p>
          </c:when>
        </c:choose>
      </section>

      <section class="block" aria-labelledby="h-histo">
        <h2 id="h-histo" class="block-title">Historique</h2>
        <%@ include file="/WEB-INF/views/common/claim-history.jspf" %>
      </section>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
