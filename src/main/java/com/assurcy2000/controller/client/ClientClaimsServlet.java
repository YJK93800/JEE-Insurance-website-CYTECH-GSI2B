package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.request.DeclareClaimRequest;
import com.assurcy2000.dto.request.UploadedFile;
import com.assurcy2000.model.Claim;
import com.assurcy2000.model.ClaimAttachment;
import com.assurcy2000.model.enums.ClaimType;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.ClaimService;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Sinistres du client connecté.
 * <ul>
 *   <li>{@code GET  /client/claims} : mes sinistres ;</li>
 *   <li>{@code GET  /client/claims?id=3} : détail d'un de mes sinistres (historique, pièces justificatives) ;</li>
 *   <li>{@code GET  /client/claims?new=1} : formulaire de déclaration ;</li>
 *   <li>{@code GET  /client/claims?attachment=7} : télécharger une de mes pièces justificatives ;</li>
 *   <li>{@code POST /client/claims} : déclarer un sinistre (multipart, champ fichiers {@code "attachments"}) ;</li>
 *   <li>{@code POST /client/claims} avec {@code action=attachments} et {@code id} : ajouter des pièces
 *       à un de mes sinistres.</li>
 * </ul>
 * Les saisies sont vérifiées ici ({@link Validation}) avant l'appel au service ; {@link ClaimService}
 * vérifie ensuite ce qui demande la base (contrat du client et actif, date dans la période, nombre de
 * pièces déjà jointes).
 * <p>
 * Limites multipart volontairement larges (30 Mo) : la vraie règle (5 Mo par fichier, 5 fichiers)
 * est vérifiée par {@code Validation.attachments} pour afficher un message clair. Au-delà de 30 Mo,
 * Tomcat abandonne la lecture de la requête et le jeton CSRF n'est pas lu : 403. {@code app.js}
 * bloque ce cas avant l'envoi.
 */
@WebServlet("/client/claims")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 30L * 1024 * 1024, maxRequestSize = 30L * 1024 * 1024)
public class ClientClaimsServlet extends BaseServlet {

    /** Nom du champ de formulaire qui contient les fichiers joints. */
    private static final String FILES_FIELD = "attachments";

    /** Service métier des sinistres et de leurs pièces justificatives. */
    private final ClaimService claimService = new ClaimService();
    /** Service des contrats (liste des contrats actifs pour le formulaire de déclaration). */
    private final ContractService contractService = new ContractService();

    /**
     * Aiguille les requêtes GET selon le paramètre présent :
     * {@code attachment} (téléchargement d'une pièce), {@code new} (formulaire de déclaration),
     * {@code id} (détail d'un sinistre) ; sans paramètre, liste des sinistres du client.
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
        } else if (req.getParameter("new") != null) {
            showForm(req, resp, user);
        } else if (req.getParameter("id") != null) {
            showDetail(req, resp, user, idParam(req, "id"));
        } else {
            req.setAttribute("claims", claimService.listFor(user));
            render(req, resp, Views.CLIENT_CLAIMS);
        }
    }

    /**
     * Déclare un nouveau sinistre, ou ajoute des pièces si {@code action=attachments}.
     * <p>
     * Déroulement de la déclaration :
     * <ol>
     *   <li>la servlet vérifie et convertit les saisies (contrat, date, type, description,
     *       montant estimé, fichiers) ;</li>
     *   <li>le service vérifie que le contrat appartient au client, qu'il est actif et que
     *       le sinistre a eu lieu pendant sa période, puis enregistre la déclaration ;</li>
     *   <li>en cas de succès, redirection vers le détail du sinistre créé.</li>
     * </ol>
     * En cas d'erreur, le formulaire est réaffiché en 400 avec les messages et la saisie.
     *
     * @param req  requête HTTP multipart (champs {@code contractId}, {@code claimDate}, {@code type},
     *             {@code description}, {@code estimatedAmount}, {@code attachments})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP ou de la lecture multipart
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        if ("attachments".equals(RequestParams.get(req, "action"))) {
            addAttachments(req, resp, user);
            return;
        }
        List<UploadedFile> files = files(req);

        // 1. Vérification et conversion des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        DeclareClaimRequest form = new DeclareClaimRequest(
                Validation.requiredId(RequestParams.get(req, "contractId"), "contractId", "Choisissez un contrat.", errors),
                Validation.claimDate(RequestParams.get(req, "claimDate"), errors),
                Validation.claimType(RequestParams.get(req, "type"), errors),
                Validation.claimDescription(RequestParams.get(req, "description"), errors),
                Validation.amount(RequestParams.get(req, "estimatedAmount"), "estimatedAmount", "Le montant estimé",
                        Validation.CLAIM_AMOUNT_MAX, true, errors));
        Validation.attachments(files, 0, errors);

        // 2. Le service vérifie le contrat (au client, actif) et que le sinistre est pendant le contrat
        if (errors.isEmpty()) {
            try {
                Claim claim = claimService.declare(user, form, files);
                UserSession.success(req, "Sinistre " + claim.getNumber() + " déclaré.");
                redirect(req, resp, "/client/claims?id=" + claim.getId());
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        rejectForm(req, resp, errors); // la saisie est réaffichée via param.* dans claim-form.jsp
        showForm(req, resp, user);
    }

    /**
     * Ajoute des pièces justificatives à un sinistre existant du client.
     * <p>
     * La servlet vérifie les fichiers (au moins un, nombre, taille, type réel), puis le
     * service vérifie le statut du dossier et le total avec les pièces déjà jointes.
     * En cas de succès, redirection vers la section des pièces du sinistre ; sinon, la
     * page de détail est réaffichée en 400 avec les erreurs.
     *
     * @param req  requête HTTP multipart (paramètre {@code id} et champ {@code attachments})
     * @param resp réponse HTTP
     * @param user client connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP ou de la lecture multipart
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void addAttachments(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        Long id = idParam(req, "id");
        List<UploadedFile> files = files(req);

        // 1. Vérification des fichiers par la servlet (nombre, taille, type réel)
        Map<String, String> errors = new LinkedHashMap<>();
        if (files.isEmpty()) errors.put("attachments", "Choisissez au moins un fichier.");
        else Validation.attachments(files, 0, errors);

        // 2. Le service vérifie le statut du dossier et le total avec les pièces déjà jointes
        if (errors.isEmpty()) {
            try {
                int added = claimService.addAttachments(user, id, files).size();
                UserSession.success(req, added + (added > 1 ? " pièces ajoutées." : " pièce ajoutée."));
                redirect(req, resp, "/client/claims?id=" + id + "#attachments");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        rejectForm(req, resp, errors);
        showDetail(req, resp, user, id);
    }

    /**
     * Récupère les fichiers envoyés dans le champ {@value #FILES_FIELD}.
     * <p>
     * Un champ fichier laissé vide envoie une partie sans nom de fichier : elle est ignorée.
     *
     * @param req requête HTTP multipart
     * @return les fichiers envoyés (liste vide si aucun)
     * @throws IOException      en cas d'erreur de lecture
     * @throws ServletException si la requête n'est pas multipart ou dépasse les limites
     */
    private static List<UploadedFile> files(HttpServletRequest req) throws IOException, ServletException {
        List<UploadedFile> files = new ArrayList<>();
        for (Part part : req.getParts()) {
            String name = part.getSubmittedFileName();
            if (FILES_FIELD.equals(part.getName()) && name != null && !name.isBlank()) {
                files.add(new UploadedFile(name, part.getSize(), part::getInputStream));
            }
        }
        return files;
    }

    /**
     * Affiche le détail d'un sinistre du client : le sinistre, son historique et ses pièces.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user client connecté
     * @param id   identifiant du sinistre
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showDetail(HttpServletRequest req, HttpServletResponse resp, SessionUser user, Long id)
            throws ServletException, IOException {
        req.setAttribute("claim", claimService.get(user, id));
        req.setAttribute("history", claimService.history(user, id));
        req.setAttribute("attachments", claimService.attachments(user, id));
        render(req, resp, Views.CLIENT_CLAIM);
    }

    /**
     * Affiche le formulaire de déclaration, avec les contrats actifs du client et
     * les types de sinistre possibles.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user client connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showForm(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        req.setAttribute("contracts", contractService.listOwnActive(user));
        req.setAttribute("claimTypes", ClaimType.values());
        render(req, resp, Views.CLIENT_CLAIM_FORM);
    }
}
