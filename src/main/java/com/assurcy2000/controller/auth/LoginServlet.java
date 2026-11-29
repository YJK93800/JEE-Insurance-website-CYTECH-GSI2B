package com.assurcy2000.controller.auth;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.model.User;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.security.RoleFilter;
import com.assurcy2000.service.AuthService;
import com.assurcy2000.service.exceptions.AuthException;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.util.FormView;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Connexion à l'application.
 * <p>
 * URL : {@code /login}, page publique (laissée passer par {@code AuthFilter}).
 * Après connexion, l'utilisateur est renvoyé vers la page qu'il voulait ouvrir
 * avant d'être redirigé ici, si son rôle y a accès ; sinon vers l'accueil de son rôle.
 */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    /** Service d'authentification (vérification de l'email et du mot de passe). */
    private final AuthService authService = new AuthService();

    /**
     * Affiche le formulaire de connexion.
     * <p>
     * Si l'utilisateur est déjà connecté, il est redirigé directement vers
     * l'accueil de son rôle.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser current = UserSession.currentUser(req);
        if (current != null) { redirect(req, resp, current.homePath()); return; }
        render(req, resp, Views.LOGIN);
    }

    /**
     * Traite le formulaire de connexion.
     * <p>
     * Si l'email et le mot de passe sont corrects, l'utilisateur est enregistré
     * en session puis redirigé :
     * <ul>
     *   <li>vers la page mémorisée par {@code AuthFilter} avant la connexion,
     *       si son rôle y a accès ({@link RoleFilter#isAllowed}) ;</li>
     *   <li>sinon vers l'accueil de son rôle.</li>
     * </ul>
     * Sinon, le formulaire est réaffiché en 401 avec le message d'erreur et
     * l'email déjà saisi.
     *
     * @param req  requête HTTP (champs {@code email} et {@code password})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = RequestParams.get(req, "email");
        try {
            User user = authService.login(email, RequestParams.raw(req, "password"));
            SessionUser sessionUser = SessionUser.from(user);
            String saved = UserSession.login(req, sessionUser);
            String target = (saved != null && RoleFilter.isAllowed(saved, sessionUser)) ? saved : sessionUser.homePath();
            redirect(req, resp, target);
        } catch (AuthException e) {
            req.setAttribute(FormView.GLOBAL_ERROR, e.getMessage());
            req.setAttribute("email", email);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            render(req, resp, Views.LOGIN);
        }
    }
}