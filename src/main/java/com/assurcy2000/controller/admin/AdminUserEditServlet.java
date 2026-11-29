package com.assurcy2000.controller.admin;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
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
 * Correction du nom d'un utilisateur par l'administrateur ({@code admin/user-edit.jsp}),
 * quel que soit son rôle.
 * <ul>
 *   <li>{@code GET  /admin/users/edit?id=5} : formulaire pré-rempli ;</li>
 *   <li>{@code POST /admin/users/edit} avec {@code id}, {@code firstName}, {@code lastName} :
 *       {@code UserService.updateName}, puis retour à {@code /admin/users}.</li>
 * </ul>
 * Son propre compte se modifie dans {@code /profile} (le nom y est verrouillé).
 */
@WebServlet("/admin/users/edit")
public class AdminUserEditServlet extends BaseServlet {

    /** Service métier des utilisateurs. */
    private final UserService userService = new UserService();

    /**
     * Affiche le formulaire de correction du nom de l'utilisateur {@code id}.
     * <p>
     * Si l'administrateur vise son propre compte, il est redirigé vers {@code /profile}.
     * Un utilisateur introuvable donne une 404.
     *
     * @param req  requête HTTP (paramètre {@code id})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = user(req);
        Long id = idParam(req, "id");
        if (id.equals(admin.id())) {
            redirect(req, resp, "/profile");
            return;
        }
        req.setAttribute("target", userService.getById(admin, id)); // 404 si introuvable
        render(req, resp, Views.ADMIN_USER_EDIT);
    }

    /**
     * Enregistre le nouveau nom de l'utilisateur.
     * <p>
     * La servlet vérifie le prénom et le nom, puis le service vérifie les droits
     * (administrateur, et pas sur son propre compte). En cas de succès, retour à la liste
     * des utilisateurs avec un message ; sinon, le formulaire est réaffiché en 400 avec
     * les erreurs et la saisie.
     *
     * @param req  requête HTTP (champs {@code id}, {@code firstName}, {@code lastName})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = user(req);
        Long id = idParam(req, "id");

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        String firstName = Validation.firstName(RequestParams.get(req, "firstName"), errors);
        String lastName = Validation.lastName(RequestParams.get(req, "lastName"), errors);

        // 2. Le service vérifie les droits (admin, pas soi-même)
        if (errors.isEmpty()) {
            try {
                User updated = userService.updateName(admin, id, firstName, lastName);
                UserSession.success(req, "Nom corrigé : " + updated.getFirstName() + " " + updated.getLastName() + ".");
                redirect(req, resp, "/admin/users");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }

        rejectForm(req, resp, errors);
        req.setAttribute("target", userService.getById(admin, id));
        render(req, resp, Views.ADMIN_USER_EDIT); // la saisie est réaffichée via param.firstName / param.lastName
    }
}
