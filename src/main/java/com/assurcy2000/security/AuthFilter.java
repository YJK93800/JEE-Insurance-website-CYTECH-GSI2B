package com.assurcy2000.security;

import com.assurcy2000.dto.SessionUser;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import java.io.IOException;

/**
 * Filtre de connexion : toute page qui n'est pas publique demande un utilisateur connecté.
 * <p>
 * Un visiteur non connecté est redirigé vers {@code /login} ; pour une requête GET, la page
 * demandée est mémorisée pour y revenir après la connexion. Pour un utilisateur connecté, le
 * filtre met {@code currentUser} en attribut de requête et interdit la mise en cache des pages.
 * <p>
 * Ordre des filtres (web.xml) : CSRF → connexion → rôle.
 */
public class AuthFilter implements Filter {

    /**
     * Laisse passer les pages publiques et les utilisateurs connectés ; redirige les autres
     * vers la page de connexion.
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
        String path = UserSession.currentPath(req);

        if (isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }

        SessionUser user = UserSession.currentUser(req);
        if (user == null) {
            if ("GET".equals(req.getMethod())) { // on ne rejoue pas un formulaire POST
                String query = req.getQueryString();
                UserSession.rememberRedirect(req, path + (query == null ? "" : "?" + query));
            }
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        req.setAttribute("currentUser", user);
        resp.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }

    /**
     * Pages accessibles sans être connecté : connexion, inscription, CSS et JavaScript.
     *
     * @param path chemin dans l'application (sans le contexte)
     * @return {@code true} si la page est publique
     */
    private static boolean isPublic(String path) {
        return path.equals("/login")
                || path.equals("/register")
                || path.startsWith("/css/")
                || path.startsWith("/js/");
    }
}
