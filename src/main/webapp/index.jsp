<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Page d'accueil : redirige vers l'espace du rôle (SessionUser.homePath, comme HomeServlet), ou vers la connexion. --%>
<c:set var="u" value="${sessionScope.currentUser}" />
<c:choose>
  <c:when test="${not empty u}"><c:redirect url="${u.homePath()}" /></c:when>
  <c:otherwise><c:redirect url="/login" /></c:otherwise>
</c:choose>
