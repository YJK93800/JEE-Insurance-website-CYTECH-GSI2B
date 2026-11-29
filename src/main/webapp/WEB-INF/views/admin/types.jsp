<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- AdminTypesServlet
     GET  /admin/types[?id=2]  -> liste + formulaire (création, ou modification si id)
     POST /admin/types         action=save   (id vide = création ; name, description, basePrice, guaranteeIds multiples)
                               action=active (id, value=true|false)
                               action=delete (id) -> refusé si des contrats utilisent ce type
     Attributs : types      List<InsuranceTypeRow>{id, name, description, basePrice, active, guarantees, contractCount, deletable}
                 type       InsuranceType en cours de modification (absent en création)
                 guarantees List<Guarantee> (cases à cocher)   errors Map<String,String>
     Ajouter un nouveau type d'assurance = une ligne en base, aucun code à modifier.
     Mise en page « portail 2003 » : types en tableau, actions entre crochets, formulaire en dessous. --%>
<c:set var="title" value="Types d'assurance" />
<c:set var="t0" value="${type}" />
<c:set var="posted" value="${pageContext.request.method == 'POST'}" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="types" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm"><h1>Types d'assurance</h1><span class="small muted">Administration — ajouter un type ne demande aucune modification du code</span></header>
      <%@ include file="/WEB-INF/views/common/flash.jspf" %>

      <section aria-label="Liste des types">
        <c:choose>
          <c:when test="${empty types}"><p class="empty">Aucun type d'assurance.</p></c:when>
          <c:otherwise>
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Type</th><th>Description</th><th class="right">Prix de base</th><th>Garanties</th><th class="right">Contrats</th><th>État</th><th>Actions</th></tr></thead>
                <tbody>
                  <c:forEach items="${types}" var="it">
                    <tr class="${t0.id == it.id ? 'selected' : ''}">
                      <td class="strong"><c:out value="${it.name}" /></td>
                      <td><c:out value="${it.description}" /></td>
                      <td class="right"><ui:amount value="${it.basePrice}" /></td>
                      <td><c:forEach items="${it.guarantees}" var="g" varStatus="gi"><c:out value="${g.name}" />${gi.last ? '' : ', '}</c:forEach></td>
                      <td class="right">${it.contractCount}</td>
                      <td><span class="badge ${it.active ? 'badge-actif' : 'badge-suspendu'}">${it.active ? 'ACTIF' : 'DÉSACTIVÉ'}</span></td>
                      <td><div class="actions bracket">
                        <a class="btn" href="${ctx}/admin/types?id=${it.id}">Modifier</a>
                        <form method="post" action="${ctx}/admin/types"
                              <c:if test="${it.active}">data-confirm="Désactiver « ${fn:escapeXml(it.name)} » ?" data-confirm-detail="Il ne sera plus proposé pour un nouveau contrat. Vous pourrez le réactiver à tout moment." data-confirm-ok="Désactiver" data-confirm-tone="neutral"</c:if>>
                          <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
                          <input type="hidden" name="action" value="active">
                          <input type="hidden" name="id" value="${it.id}">
                          <input type="hidden" name="value" value="${not it.active}">
                          <button class="btn-link" type="submit">${it.active ? 'Désactiver' : 'Activer'}</button>
                        </form>
                        <c:if test="${it.deletable}">
                          <form method="post" action="${ctx}/admin/types" data-confirm="Supprimer le type « ${fn:escapeXml(it.name)} » ?"
                                data-confirm-detail="Ses garanties restent dans le catalogue, elles sont seulement détachées de ce type. Cette action est irréversible.">
                            <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="id" value="${it.id}">
                            <button class="btn-link danger" type="submit">Supprimer</button>
                          </form>
                        </c:if>
                      </div></td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
            <p class="xsmall muted">Un type utilisé par des contrats ne peut pas être supprimé, seulement désactivé.</p>
          </c:otherwise>
        </c:choose>
      </section>


        <%-- Valeurs du formulaire : celles envoyées après une erreur, sinon celles du type modifié --%>
        <c:set var="vName" value="${posted ? param.name : t0.name}" />
        <c:set var="vDescription" value="${posted ? param.description : t0.description}" />
        <c:set var="vPrice" value="${posted ? param.basePrice : t0.basePrice}" />
        <form class="form" method="post" action="${ctx}/admin/types" novalidate data-validate>
          <%@ include file="/WEB-INF/views/common/csrf.jspf" %>
          <input type="hidden" name="action" value="save">
          <input type="hidden" name="id" value="${t0.id}">
          <c:if test="${not empty t0}">
            <div class="alert alert-warn"><span>Les contrats existants gardent leur prime et leurs garanties ; les changements valent pour les prochains contrats.</span></div>
          </c:if>
          <fieldset class="form-grid shaded">
          <legend>${empty t0 ? 'Nouveau type' : 'Modifier le type'}<c:if test="${not empty t0}"> « <c:out value="${t0.name}" /> »</c:if></legend>
          <ui:field name="name" label="Nom * :" required="true" value="${vName}" extra="maxlength='100' placeholder='Ex. : Assurance animaux'" />
          <label class="field ${not empty errors.description ? 'has-error' : ''}">Description :
            <textarea name="description" rows="3" maxlength="500"><c:out value="${vDescription}" /></textarea>
            <c:if test="${not empty errors.description}"><span class="field-error"><c:out value="${errors.description}" /></span></c:if>
          </label>
          <ui:field name="basePrice" label="Prix de base mensuel (€) * :" type="number" required="true" value="${vPrice}" extra="min='0.01' step='0.01'" />
          <%-- Sans JavaScript : simple liste de cases. Avec JavaScript (app.js, data-guarantee-select) :
               recherche sur le nom, « Tout cocher / Tout décocher » et compteur « N sur M ». --%>
          <fieldset class="${not empty errors.guaranteeIds ? 'has-error' : ''}" data-guarantee-select>
            <legend>Garanties disponibles *</legend>
            <div class="gp-list" data-gs-list>
            <c:forEach items="${guarantees}" var="g">
              <c:set var="checked" value="false" />
              <c:choose>
                <c:when test="${posted}">
                  <c:forEach items="${paramValues.guaranteeIds}" var="pid"><c:if test="${pid == g.id}"><c:set var="checked" value="true" /></c:if></c:forEach>
                </c:when>
                <c:otherwise>
                  <c:forEach items="${t0.guarantees}" var="tg"><c:if test="${tg.id == g.id}"><c:set var="checked" value="true" /></c:if></c:forEach>
                </c:otherwise>
              </c:choose>
              <label class="gp-row gp-row-sm" title="${fn:escapeXml(g.description)}">
                <input type="checkbox" name="guaranteeIds" value="${g.id}" ${checked ? 'checked' : ''}>
                <span class="gp-name"><c:out value="${g.name}" /></span>
              </label>
            </c:forEach>
            </div>
            <c:if test="${empty guarantees}"><p class="small muted">Aucune garantie : créez-en d'abord depuis l'espace agent.</p></c:if>
            <c:if test="${not empty errors.guaranteeIds}"><span class="field-error"><c:out value="${errors.guaranteeIds}" /></span></c:if>
          </fieldset>
          <div class="form-actions">
            <c:if test="${not empty t0}"><a class="btn" href="${ctx}/admin/types">Annuler</a></c:if>
            <button type="submit" class="btn btn-primary">${empty t0 ? 'Créer' : 'Enregistrer'}</button>
          </div>
          </fieldset>
        </form>
    </div>
  </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
