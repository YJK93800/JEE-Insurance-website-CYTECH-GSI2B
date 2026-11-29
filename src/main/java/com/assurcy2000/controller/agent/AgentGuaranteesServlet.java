package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.GuaranteeRequest;
import com.assurcy2000.model.Guarantee;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.GuaranteeService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Catalogue des garanties, géré par l'agent (section 2.4).
 * <ul>
 *   <li>{@code GET  /agent/guarantees[?id=4]} : liste + formulaire (création, ou modification de la garantie 4) ;</li>
 *   <li>{@code POST /agent/guarantees} avec {@code action=save} : création si {@code id} est vide, sinon
 *       modification ; champs {@code name}, {@code description}, {@code coverageLimit}, {@code deductible} ;</li>
 *   <li>{@code POST /agent/guarantees} avec {@code action=delete} et {@code id} : suppression,
 *       refusée si un contrat utilise la garantie.</li>
 * </ul>
 * L'association garantie ↔ contrat se fait dans le formulaire de contrat ({@link ContractFormServlet}).
 */
@WebServlet("/agent/guarantees")
public class AgentGuaranteesServlet extends BaseServlet {

    /** Service métier des garanties. */
    private final GuaranteeService guaranteeService = new GuaranteeService();

    /**
     * Affiche la liste des garanties et le formulaire : création par défaut,
     * modification de la garantie {@code id} si ce paramètre est présent.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, user(req), optionalIdParam(req, "id"));
    }

    /**
     * Supprime une garantie si {@code action=delete}, sinon l'enregistre (création ou modification).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        if ("delete".equals(RequestParams.get(req, "action"))) {
            delete(req, resp, user);
        } else {
            save(req, resp, user);
        }
    }

    /**
     * Crée ou modifie une garantie.
     * <p>
     * La servlet vérifie les saisies (nom, description, plafond, franchise), puis le
     * service vérifie que le nom est unique et que la franchise ne dépasse pas le plafond.
     * En cas de succès, redirection vers la liste avec un message ; sinon, le formulaire
     * est réaffiché en 400 avec les erreurs.
     *
     * @param req  requête HTTP (champs {@code id}, {@code name}, {@code description},
     *             {@code coverageLimit}, {@code deductible})
     * @param resp réponse HTTP
     * @param user agent connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void save(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        Long id = optionalIdParam(req, "id");

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validation.guaranteeName(RequestParams.get(req, "name"), errors);
        String description = Validation.description(RequestParams.get(req, "description"), errors);
        BigDecimal coverageLimit = Validation.amount(RequestParams.get(req, "coverageLimit"),
                "coverageLimit", "Le plafond", Validation.GUARANTEE_AMOUNT_MAX, false, errors);
        BigDecimal deductible = Validation.amount(RequestParams.get(req, "deductible"),
                "deductible", "La franchise", Validation.GUARANTEE_AMOUNT_MAX, false, errors);

        // 2. Le service vérifie le nom unique et franchise <= plafond
        if (errors.isEmpty()) {
            GuaranteeRequest form = new GuaranteeRequest(name, description, coverageLimit, deductible);
            try {
                Guarantee g = id == null
                        ? guaranteeService.create(user, form)
                        : guaranteeService.update(user, id, form);
                UserSession.success(req, "Garantie « " + g.getName() + " » " + (id == null ? "créée." : "enregistrée."));
                redirect(req, resp, "/agent/guarantees");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        rejectForm(req, resp, errors);
        show(req, resp, user, id);
    }

    /**
     * Supprime une garantie, puis revient à la liste avec un message de succès ou d'erreur
     * (suppression refusée si un contrat utilise la garantie).
     *
     * @param req  requête HTTP (paramètre {@code id})
     * @param resp réponse HTTP
     * @param user agent connecté
     * @throws IOException en cas d'erreur lors de la redirection
     */
    private void delete(HttpServletRequest req, HttpServletResponse resp, SessionUser user) throws IOException {
        Long id = idParam(req, "id");
        try {
            String name = guaranteeService.delete(user, id);
            UserSession.success(req, "Garantie « " + name + " » supprimée.");
        } catch (ValidationException e) {
            UserSession.error(req, e.firstMessage());
        }
        redirect(req, resp, "/agent/guarantees");
    }

    /**
     * Affiche la liste des garanties et le formulaire.
     * <p>
     * Les erreurs éventuelles ont déjà été posées par {@code rejectForm}.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user agent connecté
     * @param id   garantie en cours de modification ({@code null} = formulaire de création ;
     *             404 si la garantie est inconnue)
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void show(HttpServletRequest req, HttpServletResponse resp, SessionUser user, Long id)
            throws ServletException, IOException {
        req.setAttribute("guarantees", guaranteeService.listForAgent(user));
        if (id != null) req.setAttribute("guarantee", guaranteeService.get(user, id)); // 404 si inconnue
        render(req, resp, Views.AGENT_GUARANTEES);
    }
}
