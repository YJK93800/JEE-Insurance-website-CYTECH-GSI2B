package com.assurcy2000.controller.auth;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.security.UserSession;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Déconnexion de l'utilisateur.
 * <p>
 * URL : {@code /logout}, uniquement en POST : une action qui modifie l'état ne
 * passe jamais par un GET. Le formulaire de la sidebar envoie le jeton CSRF,
 * vérifié par {@code CsrfFilter}.
 */
@WebServlet("/logout")
public class LogoutServlet extends BaseServlet {

    /**
     * Déconnecte l'utilisateur et le renvoie vers la page de connexion.
     * <p>
     * La session est invalidée (utilisateur, jeton CSRF, etc.), puis le message
     * « Vous avez été déconnecté. » est placé dans une nouvelle session pour
     * être affiché sur la page de connexion.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws IOException en cas d'erreur lors de la redirection
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        UserSession.logout(req);  // invalide la session : utilisateur, jeton CSRF, etc.
        UserSession.success(req, "Vous avez été déconnecté."); // dans une nouvelle session
        redirect(req, resp, "/login");
    }
}