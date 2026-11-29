package com.assurcy2000.controller.admin;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.Role;
import com.assurcy2000.service.UserService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Gestion des comptes par l'administrateur ({@code admin/users.jsp}).
 * <ul>
 *   <li>{@code GET  /admin/users} : liste de tous les utilisateurs ;</li>
 *   <li>{@code POST /admin/users} avec {@code action=active}, {@code id} et {@code value=true|false} :
 *       activer / désactiver un compte ;</li>
 *   <li>{@code POST /admin/users} avec {@code action=role}, {@code id} et {@code role} :
 *       changer le rôle d'un utilisateur.</li>
 * </ul>
 * La correction du nom se fait dans {@link AdminUserEditServlet}.
 */
@WebServlet("/admin/users")
public class AdminUsersServlet extends BaseServlet {

    /** Rôles acceptés pour l'action {@code role}. */
    private static final Set<String> ROLES = Set.of(Role.CLIENT, Role.AGENT, Role.ADMIN);

    /** Service métier des utilisateurs. */
    private final UserService userService = new UserService();

    /**
     * Affiche la liste de tous les utilisateurs.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        showList(req, resp, user(req));
    }

    /**
     * Exécute une action sur le compte {@code id}, selon le champ {@code action} :
     * <ul>
     *   <li>{@code active} : active ou désactive le compte ({@code value} doit valoir
     *       {@code "true"} ou {@code "false"}) ;</li>
     *   <li>{@code role} : change le rôle ({@code role} doit être l'un des trois rôles).</li>
     * </ul>
     * La servlet vérifie la valeur saisie, puis le service vérifie les droits. En cas de
     * succès, retour à la liste ; sinon, la liste est réaffichée en 400 avec les erreurs.
     *
     * @param req  requête HTTP (paramètres {@code id}, {@code action}, {@code value} ou {@code role})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = user(req);
        try {
            Long id = idParam(req, "id");
            switch (RequestParams.get(req, "action")) {
                case "active" -> {
                    // Vérification de la saisie par la servlet : uniquement true ou false
                    String value = RequestParams.get(req, "value");
                    if (!value.equals("true") && !value.equals("false")) {
                        throw new ValidationException(Map.of("value", "Valeur invalide."));
                    }
                    userService.setActive(admin, id, Boolean.parseBoolean(value));
                }
                case "role" -> {
                    // Vérification de la saisie par la servlet : un des trois rôles
                    String role = RequestParams.get(req, "role");
                    if (!ROLES.contains(role)) throw new ValidationException(Map.of("role", "Rôle inconnu."));
                    userService.changeRole(admin, id, role);
                }
                default -> throw new ValidationException(Map.of("action", "Action inconnue."));
            }
            redirect(req, resp, "/admin/users");
        } catch (ValidationException e) {
            rejectForm(req, resp, e.getErrors());
            showList(req, resp, admin);
        }
    }

    /**
     * Affiche la liste de tous les utilisateurs.
     * <p>
     * Les erreurs éventuelles ont déjà été posées par {@code rejectForm}.
     *
     * @param req   requête HTTP
     * @param resp  réponse HTTP
     * @param admin administrateur connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showList(HttpServletRequest req, HttpServletResponse resp, SessionUser admin)
            throws ServletException, IOException {
        req.setAttribute("users", userService.listAll(admin));
        render(req, resp, Views.ADMIN_USERS);
    }
}
