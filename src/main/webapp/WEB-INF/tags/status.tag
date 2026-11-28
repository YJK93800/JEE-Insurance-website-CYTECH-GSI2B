<%@ tag pageEncoding="UTF-8" body-content="empty" description="Badge coloré pour un statut (contrat, sinistre, paiement)" %>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ attribute name="label" required="false" type="java.lang.String" %>
<%@ taglib prefix="c"  uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- value : un enum (ContractStatus, ClaimStatus, PaymentStatus) ou son nom.
     La classe CSS est le nom de l'enum en minuscules : ACTIF -> badge-actif, EN_ANALYSE -> badge-en_analyse.
     Texte affiché : label s'il est donné, sinon le libellé de l'enum (getLabel()),
     sinon (value est une simple chaîne) le nom sans les « _ ». --%>
<c:set var="code" value="${fn:toUpperCase(value)}" />
<c:set var="text" value="${label}" />
<c:if test="${empty text}">
  <c:catch var="notAnEnum"><c:set var="text" value="${value.label}" /></c:catch>
</c:if>
<c:if test="${empty text}"><c:set var="text" value="${fn:replace(code, '_', ' ')}" /></c:if>
<span class="badge badge-${fn:toLowerCase(code)}">${fn:toUpperCase(text)}</span>
