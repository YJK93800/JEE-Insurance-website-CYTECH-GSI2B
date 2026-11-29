<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- AgentClaimsServlet (Views.AGENT_CLAIMS : liste et détail)
     GET  /agent/claims[?status=EN_ANALYSE&q=texte]  -> liste : attributs result ClaimSearchResult
                                                        (claims, status, total, countByStatus), statuses ClaimStatus[]
     GET  /agent/claims?id=93                        -> détail : attributs claim Claim, history List<ClaimHistory>
     POST /agent/claims  id, action=status, status=EN_ANALYSE|ACCEPTE|REFUSE  -> ClaimService.changeStatus
     POST /agent/claims  id, action=indemnify, amount                         -> ClaimService.indemnify
     POST /agent/claims  id, action=comment, content                          -> ClaimService.addComment
     Détail : attribut attachments List<ClaimAttachment> (téléchargement : GET ${base}?attachment=ID)
     Détail : attribut comments List<ClaimComment> (content, createdAt, author{firstName, lastName}), notes internes
     En cas d'erreur, le détail est réaffiché avec errors Map<String,String> (clés : status, amount, content, action).
     Aussi utilisée par l'admin (/admin/claims) en consultation seule : les formulaires ne sont pas affichés.
     La recherche, le filtre par statut et les compteurs des onglets sont calculés par ClaimService.search.
     Claim : contract, contract.client et agent sont chargés (pas contract.insuranceType).
     Mise en page « portail 2003 » : une colonne, blocs à titre en bandeau bleu, formulaires en cadres. --%>
<c:set var="title" value="Sinistres" />
<c:set var="isAgent" value="${sessionScope.currentUser.isAgent()}" />
<c:set var="base" value="${isAgent ? '/agent/claims' : '/admin/claims'}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="claims" /></jsp:include>
  <main class="main">
    <div class="container">
<c:choose>
  <%-- ===================== Détail d'un sinistre ===================== --%>
  <c:when test="${not empty claim}">
      <header class="stack-sm">
        <span class="small"><a href="${ctx}${base}">${isAgent ? 'Sinistres à traiter' : 'Tous les sinistres'}</a> » <strong><c:out value="${claim.number}" /></strong></span>
        <h1>Sinistre <c:out value="${claim.number}" /> <span class="title-status">[<ui:status value="${claim.status}" />]</span></h1>
        <span class="small muted"><c:out value="${claim.contract.client.firstName} ${claim.contract.client.lastName}" /> — contrat <c:out value="${claim.contract.number}" /> — <ui:claimType value="${claim.type}" /></span>
      </header>
      <%@ include file="/WEB-INF/views/common/flash.jspf" %>
      <c:if test="${not empty errors.action}"><div class="alert alert-error" role="alert"><span><c:out value="${errors.action}" /></span></div></c:if>

      <section class="block" aria-labelledby="h-suivi">
        <h2 id="h-suivi" class="block-title">Avancement</h2>
        <%@ include file="/WEB-INF/views/common/claim-timeline.jspf" %>
      </section>

      <section class="block" aria-labelledby="h-decl">
        <h2 id="h-decl" class="block-title">Déclaration</h2>
        <table class="table info-table">
          <tbody>
            <tr><th scope="row">Survenu le</th><td><ui:date value="${claim.claimDate}" /></td></tr>
            <tr><th scope="row">Déclaré le</th><td><ui:date value="${claim.declaredAt}" /></td></tr>
            <tr><th scope="row">Montant estimé</th><td class="strong"><ui:amount value="${claim.estimatedAmount}" /></td></tr>
            <c:if test="${not empty claim.indemnifiedAmount}">
              <tr><th scope="row">Indemnisation</th><td class="strong"><ui:amount value="${claim.indemnifiedAmount}" /><c:if test="${not empty claim.indemnificationDate}"> le <ui:date value="${claim.indemnificationDate}" /></c:if></td></tr>
            </c:if>
            <tr><th scope="row">Client</th><td><c:out value="${claim.contract.client.firstName} ${claim.contract.client.lastName}" /> <span class="muted">— <c:out value="${claim.contract.client.email}" /></span></td></tr>
            <tr><th scope="row">Agent en charge</th><td><c:choose><c:when test="${not empty claim.agent}"><c:out value="${claim.agent.firstName} ${claim.agent.lastName}" /></c:when><c:otherwise>—</c:otherwise></c:choose></td></tr>
            <tr><th scope="row">Description</th><td><i>« <c:out value="${claim.description}" /> »</i></td></tr>
          </tbody>
        </table>
      </section>

      <section class="block" id="attachments" aria-labelledby="h-att">
        <h2 id="h-att" class="block-title">Pièces justificatives</h2>
        <c:set var="attachmentUrl" value="${ctx}${base}?attachment=" />
        <%@ include file="/WEB-INF/views/common/claim-attachments.jspf" %>
      </section>

      <c:if test="${isAgent}">
        <%-- Transitions autorisées par ClaimService : DECLARE -> EN_ANALYSE ; EN_ANALYSE -> ACCEPTE | REFUSE --%>
        <c:if test="${claim.status.underReview}">
          <form class="form" method="post" action="${ctx}/agent/claims" novalidate data-validate>
            <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
            <input type="hidden" name="id" value="${claim.id}">
            <input type="hidden" name="action" value="status">
            <fieldset class="form-grid shaded">
              <legend>Changer le statut</legend>
              <label class="field ${not empty errors.status ? 'has-error' : ''}">Nouveau statut :
                <select name="status" required>
                  <c:choose>
                    <c:when test="${claim.status == 'DECLARE'}"><option value="EN_ANALYSE">Passer en analyse</option></c:when>
                    <c:otherwise>
                      <option value="ACCEPTE">Accepter</option>
                      <option value="REFUSE">Refuser</option>
                    </c:otherwise>
                  </c:choose>
                </select>
                <c:if test="${not empty errors.status}"><span class="field-error"><c:out value="${errors.status}" /></span></c:if>
              </label>
              <div class="form-actions"><button type="submit" class="btn btn-primary">Enregistrer</button></div>
            </fieldset>
          </form>
        </c:if>

        <c:if test="${claim.status == 'ACCEPTE'}">
          <form class="form" method="post" action="${ctx}/agent/claims" novalidate data-validate>
            <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
            <input type="hidden" name="id" value="${claim.id}">
            <input type="hidden" name="action" value="indemnify">
            <fieldset class="form-grid shaded">
              <legend>Indemniser</legend>
              <ui:field name="amount" label="Montant de l'indemnisation (€) * :" type="number" required="true"
                        extra="min='0.01' step='0.01' inputmode='decimal'"
                        help="Le sinistre passera au statut INDEMNISÉ." />
              <div class="form-actions"><button type="submit" class="btn btn-primary">Indemniser</button></div>
            </fieldset>
          </form>
        </c:if>
      </c:if>

      <section class="block" id="comments" aria-labelledby="h-comm">
        <h2 id="h-comm" class="block-title">Commentaires internes <span class="block-title-note">(non visibles par le client)</span></h2>
        <c:choose>
          <c:when test="${empty comments}"><p class="small muted">Aucun commentaire.</p></c:when>
          <c:otherwise>
            <ul class="comment-list" aria-label="Commentaires de l'agent">
              <c:forEach var="cm" items="${comments}">
                <li>
                  <span class="xsmall muted"><c:out value="${cm.author.firstName} ${cm.author.lastName}" /> — <ui:date value="${cm.createdAt}" /><c:if test="${not empty cm.createdAt}"> à ${cm.createdAt.hour lt 10 ? '0' : ''}${cm.createdAt.hour}h${cm.createdAt.minute lt 10 ? '0' : ''}${cm.createdAt.minute}</c:if></span>
                  <p class="comment"><c:out value="${cm.content}" /></p>
                </li>
              </c:forEach>
            </ul>
          </c:otherwise>
        </c:choose>

        <c:if test="${isAgent}">
          <form class="form upload-box" method="post" action="${ctx}/agent/claims" novalidate data-validate>
            <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
            <input type="hidden" name="id" value="${claim.id}">
            <input type="hidden" name="action" value="comment">
            <label class="field ${not empty errors.content ? 'has-error' : ''}">Ajouter un commentaire :
              <textarea name="content" rows="3" maxlength="2000" required
                        <c:if test="${not empty errors.content}">aria-invalid="true" aria-describedby="e-content"</c:if>><c:out value="${param.action == 'comment' ? param.content : ''}" /></textarea>
              <c:if test="${not empty errors.content}"><span class="field-error" id="e-content"><c:out value="${errors.content}" /></span></c:if>
            </label>
            <div><button type="submit" class="btn btn-primary">Publier</button></div>
          </form>
        </c:if>
      </section>

      <section class="block" aria-labelledby="h-histo">
        <h2 id="h-histo" class="block-title">Historique</h2>
        <%@ include file="/WEB-INF/views/common/claim-history.jspf" %>
      </section>
  </c:when>

  <%-- ===================== Liste des sinistres ===================== --%>
  <c:otherwise>
      <header class="stack-sm">
        <h1>${isAgent ? 'Sinistres à traiter' : 'Tous les sinistres'}</h1>
        <span class="small muted">${isAgent ? 'Espace agent' : 'Administration'} — ${result.total} sinistre(s)</span>
      </header>
      <c:if test="${not isAgent}"><div class="alert alert-info"><span>Consultation seule : les modifications se font depuis l'espace agent.</span></div></c:if>
      <form class="search search-box" method="get" action="${ctx}${base}" role="search">
        <c:if test="${not empty param.status}"><input type="hidden" name="status" value="${fn:escapeXml(param.status)}"></c:if>
        <label class="field">Rechercher :
          <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="N° de sinistre, client, contrat…">
        </label>
        <button class="btn btn-primary" type="submit">Rechercher</button>
      </form>
      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <nav class="filters" aria-label="Filtrer par statut">
        <span>Afficher :</span>
        <c:url var="linkAll" value="${base}"><c:param name="q" value="${param.q}" /></c:url>
        <a href="${linkAll}" class="${empty result.status ? 'active' : ''}">Tous (${result.total})</a>
        <c:forEach items="${statuses}" var="st">
          <c:url var="linkStatus" value="${base}"><c:param name="status" value="${st}" /><c:param name="q" value="${param.q}" /></c:url>
          <a href="${linkStatus}" class="${result.status == st ? 'active' : ''}"><c:out value="${st.label}" /> (${result.countByStatus[st]})</a>
        </c:forEach>
      </nav>

      <section aria-label="Liste des sinistres">
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>N° sinistre</th><th>Client</th><th>Contrat</th><th>Type</th><th>Déclaré le</th><th class="right">Estimé</th><th>Statut</th></tr></thead>
            <tbody>
              <c:forEach items="${result.claims}" var="clm">
                  <tr>
                    <td class="strong"><a href="${ctx}${base}?id=${clm.id}"><c:out value="${clm.number}" /></a></td>
                    <td><c:out value="${clm.contract.client.firstName} ${clm.contract.client.lastName}" /></td>
                    <td><c:out value="${clm.contract.number}" /></td>
                    <td><ui:claimType value="${clm.type}" /></td>
                    <td><ui:date value="${clm.declaredAt}" /></td>
                    <td class="right strong"><ui:amount value="${clm.estimatedAmount}" /></td>
                    <td><ui:status value="${clm.status}" /></td>
                  </tr>
              </c:forEach>
              <c:if test="${empty result.claims}"><tr><td colspan="7" class="empty">Aucun sinistre pour ce filtre.</td></tr></c:if>
            </tbody>
          </table>
        </div>
      </section>
  </c:otherwise>
</c:choose>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
