<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- Mise en page « portail 2003 » : conversation en pleine largeur, deux encadrés en dessous.
     GET  /client/assistant[?q=question]  -> cette vue (AssistantServlet)
     POST /client/assistant/message (JSON {"message": "..."} ) -> AssistantServlet
          répond {"reply": "..."} ou {"error": "..."}.
          C'est la servlet qui appelle l'API d'IA avec les données du client : la clé d'API reste côté serveur.
     Attribut attendu : overview (record AssistantService.Overview, lu directement par l'EL)
                          contractCount, guaranteeCount, claimCount, paymentCount (int)
                          referentAgent Map firstName / lastName / email (peut être null) --%>
<c:set var="title" value="Assistant IA" />
<!DOCTYPE html>
<html lang="fr">
<head><%@ include file="/WEB-INF/views/common/head.jspf" %></head>
<body>
<div class="app">
  <jsp:include page="/WEB-INF/views/common/sidebar.jsp"><jsp:param name="active" value="assistant" /></jsp:include>
  <main class="main">
    <div class="container">
      <header class="stack-sm">
        <h1 id="h-chat">Assistant AssurCY2000</h1>
        <span class="small muted">Répond à partir de vos contrats, garanties, paiements et sinistres</span>
      </header>

      <section class="card chat" aria-labelledby="h-chat">
        <header class="chat-head between">
          <h2>Conversation</h2>
          <button type="button" class="btn btn-sm" data-chat-reset>Nouvelle conversation</button>
        </header>

        <div class="chat-body" data-chat-body aria-live="polite">
          <div class="msg bot">Bonjour <c:out value="${sessionScope.currentUser.firstName}" />, je peux vous renseigner sur vos contrats, vos garanties, vos paiements et le suivi de vos sinistres. Que souhaitez-vous savoir ?</div>
        </div>

        <div class="chat-foot">
          <div class="inline">
            <c:forEach items="${['Quels sont mes contrats actifs ?', 'Quelles garanties possède mon assurance automobile ?', 'Comment déclarer un sinistre ?', 'Quels documents dois-je fournir pour mon sinistre ?', 'Quelle est la différence entre vol et incendie ?', 'Où en est mon dernier sinistre ?']}" var="suggestion">
              <button type="button" class="suggestion" data-suggestion>${suggestion}</button>
            </c:forEach>
          </div>
          <form class="chat-form" data-chat-form action="${ctx}/client/assistant/message" data-initial-question="${fn:escapeXml(param.q)}">
            <label class="field">Votre question :
              <textarea name="message" rows="2" maxlength="500" required placeholder="Ex. : quels documents dois-je fournir pour mon sinistre ?"></textarea>
            </label>
            <button type="submit" class="btn btn-primary">Envoyer</button>
          </form>
          <span class="xsmall muted">Réponses générées par IA à partir de vos données. Pour une décision sur un dossier, seul votre agent fait foi.</span>
        </div>
      </section>

      <div class="row stretch">
        <section class="side-box col-half" aria-labelledby="h-ctx">
          <h2 id="h-ctx" class="side-box-head light">Ce que l'assistant consulte</h2>
          <div class="side-box-body">
            <div class="between"><span>Contrats</span><strong>${overview.contractCount}</strong></div>
            <div class="between"><span>Garanties</span><strong>${overview.guaranteeCount}</strong></div>
            <div class="between"><span>Sinistres</span><strong>${overview.claimCount}</strong></div>
            <div class="between"><span>Paiements</span><strong>${overview.paymentCount}</strong></div>
            <span class="xsmall muted">Uniquement les données de votre compte, envoyées avec votre question.</span>
          </div>
        </section>
        <c:if test="${not empty overview.referentAgent}">
          <section class="side-box col-half note-box" aria-labelledby="h-help">
            <h2 id="h-help" class="side-box-head light">Besoin d'un humain ?</h2>
            <div class="side-box-body">
              Votre agent <strong><c:out value="${overview.referentAgent.firstName} ${overview.referentAgent.lastName}" /></strong> répond sous 48 h ouvrées.<br>
              <a href="mailto:${fn:escapeXml(overview.referentAgent.email)}">» Écrire à mon agent</a>
            </div>
          </section>
        </c:if>
      </div>
    </div>
  </main>
</div>
<script>window.CSRF_TOKEN = "${fn:escapeXml(sessionScope.csrfToken)}";</script>
<script src="${ctx}/js/app.js"></script>
<script src="${ctx}/js/assistant.js"></script>
</body>
</html>
