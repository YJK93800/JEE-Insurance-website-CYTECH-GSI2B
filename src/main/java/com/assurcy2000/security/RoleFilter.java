package com.assurcy2000.security;

import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.Role;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Contrôle d'accès par rôle, selon le préfixe de l'URL.
 * {@link #RULES} est la seule définition de « quel rôle a accès à quel espace » :
 * le filtre l'applique à chaque requête et {@code LoginServlet} l'utilise (via {@link #isAllowed})
 * pour vérifier la page mémorisée avant d'y rediriger après la connexion.
 */
public class RoleFilter implements Filter {

    /**
     * Préfixe d'URL → rôles autorisés. L'espace agent est aussi ouvert à l'administrateur.
     */
    private static final Map<String, Set<String>> RULES = Map.of(
            "/client/", Set.of(Role.CLIENT),
            "/agent/", Set.of(Role.AGENT, Role.ADMIN),
            "/admin/", Set.of(Role.ADMIN));

    /**
     * Répond 403 si le rôle de l'utilisateur n'a pas accès à l'espace demandé.
     *
     * @param request  requête HTTP
     * @param response réponse HTTP
     * @param chain    suite des filtres
     * @throws IOException      en cas d'erreur d'entrée/sortie
     * @throws ServletException en cas d'erreur d'un filtre ou de la servlet
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        if (!isAllowed(UserSession.currentPath(req), UserSession.currentUser(req))) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }

    /**
     * La page est-elle accessible pour cet utilisateur ?
     * Les pages hors {@code /client/}, {@code /agent/} et {@code /admin/} ne dépendent pas du rôle.
     *
     * @param path chemin dans l'application, avec ou sans query string ({@code "/admin/users?id=3"})
     * @param user utilisateur connecté (peut être {@code null})
     * @return {@code true} si l'utilisateur peut ouvrir cette page
     */
    public static boolean isAllowed(String path, SessionUser user) {
        int query = path.indexOf('?');
        // "/" final : "/admin" doit être traité comme "/admin/"
        String normalized = (query >= 0 ? path.substring(0, query) : path) + "/";
        for (var rule : RULES.entrySet()) {
            if (normalized.startsWith(rule.getKey())) {
                return user != null && rule.getValue().contains(user.role());
            }
        }
        return true;
    }
}
