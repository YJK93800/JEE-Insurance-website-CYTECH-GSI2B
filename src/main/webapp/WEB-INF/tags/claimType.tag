<%@ tag pageEncoding="UTF-8" body-content="empty" description="Libellé français d'un ClaimType" %>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- value : un ClaimType ; affiche son libellé (ClaimType.label). Une simple chaîne est affichée telle quelle. --%>
<c:choose>
  <c:when test="${empty value}">—</c:when>
  <c:otherwise>
    <c:catch var="notAnEnum"><c:set var="text" value="${value.label}" /></c:catch>
    <c:out value="${empty text ? value : text}" />
  </c:otherwise>
</c:choose>
