package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.Contract;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Actions de statut sur un contrat (boutons de {@code agent/contracts.jsp}).
 * <ul>
 *   <li>{@code POST /agent/contracts/action} avec {@code contractId} et
 *       {@code action = activate | suspend | renew} : retour à la liste avec un message ;</li>
 *   <li>{@code GET  /agent/contracts/terminate?id=12} : page de confirmation de résiliation (date + motif) ;</li>
 *   <li>{@code POST /agent/contracts/terminate} : résiliation.</li>
 * </ul>
 * Les règles (quels statuts autorisent quelle action) sont dans {@code ContractService}.
 */
@WebServlet({"/agent/contracts/action", "/agent/contracts/terminate"})
public class ContractActionServlet extends BaseServlet {

    /** Service métier des contrats (changements de statut). */
    private final ContractService contractService = new ContractService();

    /**
     * Affiche la page de confirmation de résiliation ({@code /agent/contracts/terminate?id=…}).
     * <p>
     * Toute autre URL donne une 404. Si le contrat est déjà résilié ou expiré, retour
     * à la liste avec un message d'erreur.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isTerminatePage(req)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Contract contract = contractService.get(user(req), idParam(req, "id"));
        if (!contract.getStatus().isInForce()) {
            UserSession.error(req, "Le contrat " + contract.getNumber() + " est déjà résilié ou expiré.");
            redirect(req, resp, "/agent/contracts");
            return;
        }
        showTerminateForm(req, resp, contract);
    }

    /**
     * Résilie le contrat si la requête vise {@code /agent/contracts/terminate},
     * sinon exécute l'action demandée sur le contrat {@code contractId} :
     * <ul>
     *   <li>{@code activate} : active le contrat ;</li>
     *   <li>{@code suspend} : suspend le contrat ;</li>
     *   <li>{@code renew} : crée un contrat de renouvellement (en attente) et ouvre son
     *       formulaire pour ajuster la prime et les garanties.</li>
     * </ul>
     * Une action refusée par le service est signalée par un message d'erreur sur la liste ;
     * une action inconnue donne une 400.
     *
     * @param req  requête HTTP (paramètres {@code contractId} et {@code action})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (isTerminatePage(req)) {
            terminate(req, resp);
            return;
        }

        SessionUser user = user(req);
        Long id = idParam(req, "contractId");
        String action = RequestParams.get(req, "action");
        try {
            switch (action) {
                case "activate" -> {
                    Contract c = contractService.activate(user, id);
                    UserSession.success(req, "Contrat " + c.getNumber() + " activé.");
                }
                case "suspend" -> {
                    Contract c = contractService.suspend(user, id);
                    UserSession.success(req, "Contrat " + c.getNumber() + " suspendu.");
                }
                case "renew" -> {
                    Contract c = contractService.renew(user, id);
                    UserSession.success(req, "Contrat " + c.getNumber() + " créé en renouvellement de "
                            + c.getPreviousContract().getNumber() + " (en attente). Vérifiez la prime avant de l'activer.");
                    redirect(req, resp, "/agent/contracts/edit?id=" + c.getId()); // l'agent ajuste prime / garanties
                    return;
                }
                default -> {
                    resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Action inconnue.");
                    return;
                }
            }
        } catch (ValidationException e) {
            UserSession.error(req, String.join(" ", e.getErrors().values()));
        }
        redirect(req, resp, "/agent/contracts");
    }

    /**
     * Résilie un contrat.
     * <p>
     * La servlet vérifie la date et le motif de résiliation, puis le service vérifie le
     * statut et la période du contrat. En cas de succès, retour à la liste avec un message ;
     * sinon, la page de confirmation est réaffichée en 400 avec les erreurs.
     *
     * @param req  requête HTTP (champs {@code id}, {@code terminationDate}, {@code terminationReason})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void terminate(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        Long id = idParam(req, "id");

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        LocalDate date = Validation.requiredDate(RequestParams.get(req, "terminationDate"), "terminationDate",
                "La date de résiliation", errors);
        String reason = Validation.terminationReason(RequestParams.get(req, "terminationReason"), errors);

        // 2. Le service vérifie le statut et la période du contrat
        if (errors.isEmpty()) {
            try {
                Contract c = contractService.terminate(user, id, date, reason);
                UserSession.success(req, "Contrat " + c.getNumber() + " résilié.");
                redirect(req, resp, "/agent/contracts");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }

        rejectForm(req, resp, errors);
        showTerminateForm(req, resp, contractService.get(user, id));
    }

    /**
     * Affiche la page de confirmation de résiliation.
     * <p>
     * La date proposée est aujourd'hui, ramenée dans la période du contrat
     * (entre sa date de début et sa date de fin).
     *
     * @param req      requête HTTP
     * @param resp     réponse HTTP
     * @param contract contrat à résilier
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showTerminateForm(HttpServletRequest req, HttpServletResponse resp, Contract contract)
            throws ServletException, IOException {
        LocalDate suggested = LocalDate.now();
        if (suggested.isBefore(contract.getStartDate())) suggested = contract.getStartDate();
        if (suggested.isAfter(contract.getEndDate())) suggested = contract.getEndDate();
        req.setAttribute("contract", contract);
        req.setAttribute("defaultTerminationDate", suggested);
        render(req, resp, Views.AGENT_CONTRACT_TERMINATE);
    }

    /**
     * Indique si la requête vise la page de résiliation.
     *
     * @param req requête HTTP
     * @return {@code true} pour {@code /agent/contracts/terminate}, {@code false} pour {@code /agent/contracts/action}
     */
    private static boolean isTerminatePage(HttpServletRequest req) {
        return "/agent/contracts/terminate".equals(req.getServletPath());
    }
}
