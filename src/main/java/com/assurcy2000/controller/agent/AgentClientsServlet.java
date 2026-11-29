package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.User;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.ClientService;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Consultation des clients par l'agent ({@code agent/clients.jsp}).
 * <ul>
 *   <li>{@code GET  /agent/clients?q=texte} : liste filtrée par nom, email ou téléphone ;</li>
 *   <li>{@code GET  /agent/clients?q=texte&id=5} : liste + fiche du client 5 (contrats et sinistres) à droite ;</li>
 *   <li>{@code POST /agent/clients} avec {@code action=name}, {@code id}, {@code firstName},
 *       {@code lastName}, {@code q} : correction du nom du client.</li>
 * </ul>
 * Les contrats se créent par {@link ContractFormServlet} (bouton de la fiche).
 */
@WebServlet("/agent/clients")
public class AgentClientsServlet extends BaseServlet {

    /** Service de recherche et de consultation des clients. */
    private final ClientService clientService = new ClientService();
    /** Service des utilisateurs (correction du nom). */
    private final UserService userService = new UserService();

    /**
     * Affiche la liste des clients, et la fiche d'un client si {@code id} est présent.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        showPage(req, resp, user(req));
    }

    /**
     * Corrige le nom d'un client ({@code action=name}).
     * <p>
     * La servlet vérifie le prénom et le nom, puis le service vérifie les droits
     * (un agent ne modifie que des clients, et pas lui-même). En cas de succès,
     * redirection vers la fiche du client en gardant la recherche {@code q} ;
     * sinon, la page est réaffichée en 400 avec les erreurs. Toute autre action
     * est refusée avec le message « Action inconnue ».
     *
     * @param req  requête HTTP (champs {@code id}, {@code firstName}, {@code lastName}, {@code q})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        Long id = idParam(req, "id");
        if (!"name".equals(RequestParams.get(req, "action"))) {
            showWithErrors(req, resp, user, Map.of("action", "Action inconnue."));
            return;
        }

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        String firstName = Validation.firstName(RequestParams.get(req, "firstName"), errors);
        String lastName = Validation.lastName(RequestParams.get(req, "lastName"), errors);

        // 2. Le service vérifie les droits (agent : clients seulement, pas soi-même)
        if (errors.isEmpty()) {
            try {
                User updated = userService.updateName(user, id, firstName, lastName);
                UserSession.success(req, "Nom corrigé : " + updated.getFirstName() + " " + updated.getLastName() + ".");
                String q = RequestParams.get(req, "q");
                redirect(req, resp, "/agent/clients?id=" + id
                        + (q.isEmpty() ? "" : "&q=" + URLEncoder.encode(q, StandardCharsets.UTF_8)));
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        showWithErrors(req, resp, user, errors);
    }

    /**
     * Réaffiche la page en 400 avec les erreurs ; la saisie est reprise via
     * {@code param.firstName} / {@code param.lastName} dans la JSP.
     *
     * @param req    requête HTTP
     * @param resp   réponse HTTP
     * @param user   utilisateur connecté
     * @param errors erreurs à afficher : nom du champ → message
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showWithErrors(HttpServletRequest req, HttpServletResponse resp, SessionUser user,
                                Map<String, String> errors) throws ServletException, IOException {
        rejectForm(req, resp, errors);
        showPage(req, resp, user); // la saisie est réaffichée via param.firstName / param.lastName
    }

    /**
     * Prépare et affiche la page : clients correspondant à la recherche {@code q}
     * et, si {@code id} est présent, fiche du client sélectionné (404 si ce n'est pas un client).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user utilisateur connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showPage(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        req.setAttribute("clients", clientService.search(user, RequestParams.get(req, "q")));

        // ?id=5 : fiche du client (404 si l'id n'est pas celui d'un client)
        Long id = optionalIdParam(req, "id");
        if (id != null) req.setAttribute("selection", clientService.getDetail(user, id));
        render(req, resp, Views.AGENT_CLIENTS);
    }
}
