package com.assurcy2000.controller.common;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.UpdateProfileRequest;
import com.assurcy2000.model.User;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.UserService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Page de profil de l'utilisateur connecté, commune aux trois rôles (client, agent, administrateur).
 * <p>
 * URL : {@code /profile}. La page contient deux formulaires :
 * <ul>
 *   <li>informations personnelles (email, date de naissance, téléphone, adresse) ;</li>
 *   <li>changement de mot de passe.</li>
 * </ul>
 * Hérite de {@link BaseServlet} : encodage UTF-8, {@code NotFoundException} /
 * {@code ForbiddenException} convertis en 404 / 403, et {@code user(req)} jamais {@code null}.
 */
@WebServlet("/profile")
public class ProfileServlet extends BaseServlet {

    /** Service métier des utilisateurs (lecture du compte, mise à jour, mot de passe). */
    private final UserService userService = new UserService();

    /**
     * Affiche la page de profil, pré-remplie avec les informations de l'utilisateur connecté.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        loadUser(req);
        render(req, resp, Views.PROFILE);
    }

    /**
     * Traite l'envoi de l'un des deux formulaires de la page.
     * <p>
     * Le champ caché {@code action} indique lequel : {@code "password"} pour le
     * changement de mot de passe, {@code "details"} pour les informations
     * personnelles. Toute autre valeur donne une réponse 400.
     *
     * @param req  requête HTTP contenant les champs du formulaire
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Les deux formulaires de common/profile.jsp envoient un champ caché "action"
        switch (RequestParams.get(req, "action")) {
            case "password" -> changePassword(req, resp);
            case "details"  -> updateDetails(req, resp);
            default           -> resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    /**
     * Change le mot de passe de l'utilisateur connecté.
     * <p>
     * La servlet vérifie d'abord les saisies (mot de passe actuel renseigné,
     * nouveau mot de passe valide et identique à la confirmation), puis le
     * service vérifie que le mot de passe actuel est correct. En cas d'erreur,
     * la page est réaffichée en 400 ; sinon, un message de succès est affiché
     * après redirection vers {@code /profile}.
     *
     * @param req  requête HTTP (champs {@code oldPassword}, {@code password}, {@code confirmation})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void changePassword(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Noms des champs = attributs "name" des <ui:field> de profile.jsp (les erreurs s'affichent sous ces champs)
        String oldPassword = RequestParams.raw(req, "oldPassword");
        String password = RequestParams.raw(req, "password");
        String confirmation = RequestParams.raw(req, "confirmation");

        Map<String, String> errors = new LinkedHashMap<>();
        if (oldPassword.isEmpty()) errors.put("oldPassword", "Le mot de passe actuel est obligatoire.");
        Validation.validatePassword(password, confirmation, "password", "confirmation", errors);

        if (!errors.isEmpty()) {
            showForm(req, resp, errors);
            return;
        }

        try {
            userService.changePassword(user(req), oldPassword, password);
        } catch (ValidationException e) {
            errors.putAll(e.getErrors());
            showForm(req, resp, errors);
            return;
        }

        UserSession.success(req, "Votre mot de passe a été modifié.");
        redirect(req, resp, "/profile");
    }

    /**
     * Met à jour les informations personnelles de l'utilisateur connecté.
     * <p>
     * Déroulement :
     * <ol>
     *   <li>la servlet vérifie le format des saisies ({@link Validation}) ;</li>
     *   <li>le service vérifie ce qui demande la base (email déjà utilisé par un autre compte)
     *       et enregistre les modifications ;</li>
     *   <li>l'utilisateur gardé en session est mis à jour (son email peut avoir changé).</li>
     * </ol>
     * En cas d'erreur, la page est réaffichée en 400 avec les messages sous les champs.
     *
     * @param req  requête HTTP (champs {@code email}, {@code birthDate}, {@code phone}, {@code address})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void updateDetails(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 1. Vérification des saisies par la servlet ; on garde les valeurs nettoyées renvoyées par Validation
        Map<String, String> errors = new LinkedHashMap<>();
        UpdateProfileRequest form = new UpdateProfileRequest(
                Validation.email(RequestParams.get(req, "email"), errors),
                Validation.birthDate(RequestParams.get(req, "birthDate"), errors),
                Validation.phone(RequestParams.get(req, "phone"), errors),
                Validation.address(RequestParams.get(req, "address"), errors));

        if (!errors.isEmpty()) {
            showForm(req, resp, errors); // les champs ressaisis sont réaffichés via param.xxx dans profile.jsp
            return;
        }

        // 2. Le service vérifie ce qui demande la base (email déjà utilisé par un autre compte)
        User updated;
        try {
            updated = userService.updateInfos(user(req), form);
        } catch (ValidationException e) {
            errors.putAll(e.getErrors());
            showForm(req, resp, errors);
            return;
        }

        // 3. L'email est aussi gardé en session (SessionUser) : on le remet à jour
        UserSession.refresh(req, SessionUser.from(updated));

        UserSession.success(req, "Vos informations ont été mises à jour.");
        redirect(req, resp, "/profile");
    }

    /**
     * Réaffiche la page de profil en 400 avec les erreurs de validation.
     * <p>
     * L'utilisateur est rechargé pour remplir le formulaire d'informations.
     *
     * @param req    requête HTTP
     * @param resp   réponse HTTP
     * @param errors erreurs à afficher : nom du champ → message
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showForm(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors)
            throws ServletException, IOException {
        rejectForm(req, resp, errors);
        loadUser(req);
        render(req, resp, Views.PROFILE);
    }

    /**
     * Charge depuis la base l'utilisateur connecté et le place dans l'attribut
     * de requête {@code "user"}, lu par {@code profile.jsp}.
     *
     * @param req requête HTTP
     */
    private void loadUser(HttpServletRequest req) {
        SessionUser current = user(req);
        User user = userService.getById(current, current.id());
        req.setAttribute("user", user);
    }
}
