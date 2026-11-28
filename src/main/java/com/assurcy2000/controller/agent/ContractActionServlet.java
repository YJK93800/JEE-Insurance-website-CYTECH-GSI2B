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
 * Actions de statut sur un contrat (boutons de agent/contracts.jsp).
 *   POST /agent/contracts/action      contractId + action = activate | suspend | renew  -> retour à la liste + message
 *   GET  /agent/contracts/terminate?id=12   page de confirmation (date + motif)
 *   POST /agent/contracts/terminate         résiliation
 * Les règles (quels statuts autorisent quelle action) sont dans ContractService.
 */
@WebServlet({"/agent/contracts/action", "/agent/contracts/terminate"})
public class ContractActionServlet extends BaseServlet {

    private final ContractService contractService = new ContractService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isTerminatePage(req)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Contract contract = contractService.get(user(req), idParam(req, "id"));
        if (!ContractService.isTerminable(contract)) {
            UserSession.error(req, "Le contrat " + contract.getNumber() + " est déjà résilié ou expiré.");
            redirect(req, resp, "/agent/contracts");
            return;
        }
        showTerminateForm(req, resp, contract);
    }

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

    /** Page de confirmation : date proposée = aujourd'hui, ramenée dans la période du contrat. */
    private void showTerminateForm(HttpServletRequest req, HttpServletResponse resp, Contract contract)
            throws ServletException, IOException {
        LocalDate suggested = LocalDate.now();
        if (suggested.isBefore(contract.getStartDate())) suggested = contract.getStartDate();
        if (suggested.isAfter(contract.getEndDate())) suggested = contract.getEndDate();
        req.setAttribute("contract", contract);
        req.setAttribute("defaultTerminationDate", suggested);
        render(req, resp, Views.AGENT_CONTRACT_TERMINATE);
    }

    private static boolean isTerminatePage(HttpServletRequest req) {
        return "/agent/contracts/terminate".equals(req.getServletPath());
    }
}
