package com.assurcy2000.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/**
 * Protection CSRF : toute requête qui modifie quelque chose (POST…) doit renvoyer le jeton de la session,
 * soit dans le champ caché du formulaire ({@code csrf.jspf}), soit dans l'en-tête {@code X-CSRF-Token}
 * (appels {@code fetch}).
 * <p>
 * Le jeton est créé et stocké par {@link UserSession#csrfToken} ; ce filtre ne fait que le vérifier.
 */
public class CsrfFilter implements Filter {

    /** Nom du champ caché des formulaires : le même que l'attribut de session. */
    public static final String PARAMETER = UserSession.CSRF_TOKEN;
    /**
     * Nom de l'en-tête HTTP utilisé par les appels {@code fetch}.
     */
    public static final String HEADER = "X-CSRF-Token";
    /**
     * Méthodes qui ne modifient rien : pas de vérification du jeton.
     */
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    /**
     * Vérifie le jeton CSRF des requêtes qui modifient quelque chose (tout sauf GET, HEAD, OPTIONS).
     * <p>
     * Le jeton envoyé est comparé à celui de la session en temps constant
     * ({@code MessageDigest.isEqual}). S'il manque ou ne correspond pas, la réponse est 403.
     * Le jeton de la session est créé dès la première requête, pour que tout formulaire puisse l'afficher.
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

        String token = UserSession.csrfToken(req);

        if (!SAFE_METHODS.contains(req.getMethod())) {
            String sent = req.getParameter(PARAMETER);
            if (sent == null) sent = req.getHeader(HEADER);
            boolean ok = sent != null && MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), sent.getBytes(StandardCharsets.UTF_8));
            if (!ok) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Jeton CSRF invalide ou manquant.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
