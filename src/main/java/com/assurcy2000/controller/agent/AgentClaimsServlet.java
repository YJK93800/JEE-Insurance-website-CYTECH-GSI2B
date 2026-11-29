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

/**
 * Traitement des sinistres par l'agent (et consultation par l'administrateur).
 * <ul>
 *   <li>{@code GET  /agent/claims?q=…&status=…} : liste des sinistres, avec recherche et filtre par statut ;</li>
 *   <li>{@code GET  /agent/claims?id=3} : détail d'un sinistre (historique, commentaires, pièces) ;</li>
 *   <li>{@code GET  /agent/claims?attachment=7} : télécharger une pièce justificative ;</li>
 *   <li>{@code POST /agent/claims} avec {@code action=status | indemnify | comment} et {@code id} :
 *       changer le statut, indemniser ou commenter le sinistre ;</li>
 *   <li>{@code /admin/claims} : mêmes pages pour l'administrateur.</li>
 * </ul>
 */
@WebServlet({"/agent/claims", "/admin/claims"})
public class AgentClaimsServlet extends BaseServlet {

    /** Service métier des sinistres (recherche, statut, indemnisation, commentaires, pièces). */
    private final ClaimService claimService = new ClaimService();

    /**
     * Aiguille les requêtes GET selon le paramètre présent :
     * {@code attachment} (téléchargement d'une pièce), {@code id} (détail d'un sinistre) ;
     * sans paramètre, liste des sinistres filtrée par la recherche {@code q} et le statut
     * {@code status} (statut absent ou invalide = tous).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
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
     * Traite les formulaires de la page de détail, un par action (champ caché {@code action}) :
     * {@code status} (changement de statut), {@code indemnify} (indemnisation) ou
     * {@code comment} (ajout d'un commentaire).
     * <p>
     * Chaque action vérifie d'abord ses saisies ({@link Validation}) puis appelle le service,
     * qui vérifie les droits et les règles du dossier (transitions de statut, sinistre accepté
     * avant indemnisation). En cas d'erreur, le détail est réaffiché en 400 avec les messages ;
     * sinon, redirection vers le détail du sinistre.
     *
     * @param req  requête HTTP (paramètres {@code id}, {@code action} et champs de l'action)
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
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

    /**
     * Change le statut du sinistre.
     *
     * @param req    requête HTTP (champ {@code status})
     * @param user   agent connecté
     * @param id     identifiant du sinistre
     * @param errors erreurs de saisie, complétées si le statut est absent ou invalide
     * @return l'ancre de retour ({@code ""} : haut de la page), ou {@code null} si la saisie est invalide
     * @throws com.assurcy2000.service.exceptions.ValidationException si la transition est refusée par le service
     */
    private String changeStatus(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        ClaimStatus status = RequestParams.optionalEnum(req, "status", ClaimStatus.class);
        if (status == null) {
            errors.put("status", "Choisissez le nouveau statut.");
            return null;
        }
        claimService.changeStatus(user, id, status);
        return "";
    }

    /**
     * Enregistre l'indemnisation du sinistre.
     *
     * @param req    requête HTTP (champ {@code amount})
     * @param user   agent connecté
     * @param id     identifiant du sinistre
     * @param errors erreurs de saisie, complétées si le montant est absent ou invalide
     * @return l'ancre de retour ({@code ""} : haut de la page), ou {@code null} si la saisie est invalide
     * @throws com.assurcy2000.service.exceptions.ValidationException si le service refuse l'indemnisation
     *         (par exemple sinistre non accepté)
     */
    private String indemnify(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        BigDecimal amount = Validation.amount(RequestParams.get(req, "amount"), "amount", "Le montant",
                Validation.CLAIM_AMOUNT_MAX, true, errors);
        if (amount == null) return null;
        claimService.indemnify(user, id, amount);
        return "";
    }

    /**
     * Ajoute un commentaire au sinistre.
     *
     * @param req    requête HTTP (champ {@code content})
     * @param user   agent connecté
     * @param id     identifiant du sinistre
     * @param errors erreurs de saisie, complétées si le commentaire est vide ou trop long
     * @return l'ancre de retour ({@code "#comments"}), ou {@code null} si la saisie est invalide
     */
    private String addComment(HttpServletRequest req, SessionUser user, Long id, Map<String, String> errors) {
        String content = Validation.comment(RequestParams.get(req, "content"), errors);
        if (errors.containsKey("content")) return null;
        claimService.addComment(user, id, content);
        return "#comments";
    }

    /**
     * Affiche le détail d'un sinistre : le sinistre, son historique, ses commentaires
     * et ses pièces justificatives.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user utilisateur connecté
     * @param id   identifiant du sinistre
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showDetail(HttpServletRequest req, HttpServletResponse resp, SessionUser user, Long id)
            throws ServletException, IOException {
        req.setAttribute("claim", claimService.get(user, id));
        req.setAttribute("history", claimService.history(user, id));
        req.setAttribute("comments", claimService.comments(user, id));
        req.setAttribute("attachments", claimService.attachments(user, id));
        render(req, resp, Views.AGENT_CLAIMS);
    }
}
