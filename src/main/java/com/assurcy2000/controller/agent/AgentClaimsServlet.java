package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.ClaimAttachment;
import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.service.ClaimService;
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

@WebServlet({"/agent/claims", "/admin/claims"})
public class AgentClaimsServlet extends BaseServlet {

    private final ClaimService claimService = new ClaimService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        if (req.getParameter("attachment") != null) {
            ClaimAttachment attachment = claimService.attachment(user, idParam(req, "attachment"));
            sendAttachment(resp, attachment, claimService.fileOf(attachment));
        } else if (req.getParameter("id") != null) {
            showDetail(req, resp, user, idParam(req, "id"));
        } else {
            ClaimStatus status = RequestParams.optionalEnum(req, "status", ClaimStatus.class); // null = « Tous »
            req.setAttribute("result", claimService.search(user, RequestParams.get(req, "q"), status));
            req.setAttribute("statuses", ClaimStatus.values());
            render(req, resp, Views.AGENT_CLAIMS);
        }
    }

    /**
     * Une action par formulaire de la page de détail (champ caché "action").
     * Chaque action vérifie d'abord ses saisies (Validation) puis appelle le service, qui vérifie les droits
     * et les règles du dossier (transitions, sinistre accepté avant indemnisation).
     * En cas d'erreur, le détail est réaffiché en 400 avec les messages ; sinon retour au détail.
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        Long id = idParam(req, "id");
        Map<String, String> errors = new LinkedHashMap<>();
        String anchor; // partie de la page où revenir après l'action
        try {
            anchor = switch (RequestParams.get(req, "action")) {
                case "status" -> changeStatus(req, user, id, errors);
                case "indemnify" -> indemnify(req, user, id, errors);
                case "comment" -> addComment(req, user, id, errors);
                default -> {
                    errors.put("action", "Action inconnue.");
                    yield null;
                }
            };
        } catch (ValidationException e) {
            errors.putAll(e.getErrors());
            anchor = null;
        }
        if (errors.isEmpty()) {
            redirect(req, resp, "/agent/claims?id=" + id + anchor);
            return;
        }
        rejectForm(req, resp, errors);
        showDetail(req, resp, user, id);
    }

    // Chaque action renvoie l'ancre de retour, ou null sans appeler le service si la saisie est invalide.

    private String changeStatus(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        ClaimStatus status = RequestParams.optionalEnum(req, "status", ClaimStatus.class);
        if (status == null) {
            errors.put("status", "Choisissez le nouveau statut.");
            return null;
        }
        claimService.changeStatus(user, id, status);
        return "";
    }

    private String indemnify(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        BigDecimal amount = Validation.amount(RequestParams.get(req, "amount"), "amount", "Le montant",
                Validation.CLAIM_AMOUNT_MAX, true, errors);
        if (amount == null) return null;
        claimService.indemnify(user, id, amount);
        return "";
    }

    private String addComment(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        String content = Validation.comment(RequestParams.get(req, "content"), errors);
        if (errors.containsKey("content")) return null;
        claimService.addComment(user, id, content);
        return "#comments";
    }

    private void showDetail(HttpServletRequest req, HttpServletResponse resp, SessionUser user, Long id)
            throws ServletException, IOException {
        req.setAttribute("claim", claimService.get(user, id));
        req.setAttribute("history", claimService.history(user, id));
        req.setAttribute("comments", claimService.comments(user, id));
        req.setAttribute("attachments", claimService.attachments(user, id));
        render(req, resp, Views.AGENT_CLAIMS);
    }
}
