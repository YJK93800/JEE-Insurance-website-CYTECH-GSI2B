package com.assurcy2000.controller;

import com.assurcy2000.model.ClaimAttachment;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.service.exceptions.ForbiddenException;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.security.Policy;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.util.FormView;
import com.assurcy2000.util.RequestParams;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Classe mère de toutes les servlets de l'application.
 * <p>
 * Elle centralise le comportement commun aux contrôleurs :
 * <ul>
 *   <li>lecture des requêtes en UTF-8 ;</li>
 *   <li>conversion des exceptions métier en codes HTTP
 *       ({@link NotFoundException} → 404, {@link ForbiddenException} → 403) ;</li>
 *   <li>méthodes utilitaires : utilisateur connecté, affichage d'une JSP,
 *       redirection, lecture d'identifiants, rejet de formulaire et envoi de
 *       pièces justificatives.</li>
 * </ul>
 * Les servlets concrètes héritent de cette classe et redéfinissent
 * {@code doGet} / {@code doPost}.
 */
public abstract class BaseServlet extends HttpServlet {

    /**
     * Point d'entrée de chaque requête : force l'encodage UTF-8 puis délègue à
     * {@code doGet}, {@code doPost}, etc.
     * <p>
     * Les exceptions métier levées pendant le traitement sont transformées en
     * réponses d'erreur HTTP, ce qui évite de les gérer dans chaque servlet.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur de la servlet
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            super.service(req, resp);
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (ForbiddenException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        }
    }

    /**
     * Renvoie l'utilisateur connecté.
     *
     * @param req requête HTTP courante
     * @return l'utilisateur stocké en session
     * @throws ForbiddenException si aucun utilisateur n'est connecté (→ réponse 403)
     */
    protected SessionUser user(HttpServletRequest req) {
        return Policy.requireLoggedIn(UserSession.currentUser(req));
    }

    /**
     * Affiche une vue JSP en transférant la requête (forward côté serveur,
     * l'URL du navigateur ne change pas).
     *
     * @param req  requête HTTP (ses attributs sont accessibles dans la JSP)
     * @param resp réponse HTTP
     * @param view chemin de la JSP, par exemple {@code /WEB-INF/views/client/claims.jsp}
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    protected void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher(view).forward(req, resp);
    }

    /**
     * Redirige le navigateur vers une autre page de l'application
     * (redirection HTTP 302, le navigateur fait une nouvelle requête).
     * <p>
     * Le chemin de contexte de l'application est ajouté automatiquement.
     *
     * @param req  requête HTTP courante
     * @param resp réponse HTTP
     * @param path chemin relatif à l'application, par exemple {@code /client/claims}
     * @throws IOException en cas d'erreur d'entrée/sortie
     */
    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    /**
     * Lit un identifiant obligatoire dans les paramètres de la requête.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre, par exemple {@code "id"}
     * @return l'identifiant lu
     * @throws NotFoundException si le paramètre est absent, vide ou n'est pas
     *                           un nombre valide (→ réponse 404)
     */
    protected Long idParam(HttpServletRequest req, String name) {
        Long id = RequestParams.optionalLong(req, name);
        if (id == null) throw new NotFoundException("Ressource introuvable.");
        return id;
    }

    /**
     * Lit un identifiant facultatif dans les paramètres de la requête.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre
     * @return l'identifiant lu, ou {@code null} si le paramètre est absent ou vide
     * @throws NotFoundException si le paramètre est présent mais invalide
     *                           (par exemple {@code ?id=abc}) → réponse 404
     */
    protected Long optionalIdParam(HttpServletRequest req, String name) {
        return RequestParams.get(req, name).isEmpty() ? null : idParam(req, name);
    }

    /**
     * Signale qu'un formulaire a été refusé.
     * <p>
     * Met les erreurs à disposition des JSP (attribut {@code "errors"}, lu par
     * {@code <ui:field>}) et fixe le code de réponse à 400. La page n'est pas
     * affichée par cette méthode : il reste à la réafficher (via
     * {@link #render} ou la méthode {@code show} de la servlet).
     *
     * @param req    requête HTTP
     * @param resp   réponse HTTP
     * @param errors erreurs de validation : nom du champ → message d'erreur
     */
    protected static void rejectForm(HttpServletRequest req, HttpServletResponse resp, Map<String, String> errors) {
        req.setAttribute(FormView.ERRORS, errors);
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    /**
     * Envoie une pièce justificative au navigateur, affichée dans l'onglet si
     * le navigateur sait l'ouvrir.
     * <p>
     * Les droits d'accès ont déjà été vérifiés par {@code ClaimService.attachment}.
     * Deux en-têtes de sécurité sont ajoutés :
     * <ul>
     *   <li>{@code X-Content-Type-Options: nosniff} : le navigateur ne devine
     *       pas un autre type que celui annoncé ;</li>
     *   <li>{@code Content-Security-Policy: sandbox} : aucun script contenu
     *       dans le fichier n'est exécuté.</li>
     * </ul>
     * Le nom du fichier est envoyé en deux versions : une version ASCII
     * simplifiée pour les anciens navigateurs, et la version UTF-8 complète
     * (accents compris) via {@code filename*}.
     *
     * @param resp       réponse HTTP dans laquelle écrire le fichier
     * @param attachment métadonnées de la pièce (nom d'origine, type MIME)
     * @param file       chemin du fichier sur le disque
     * @throws NotFoundException si le fichier n'existe pas sur le disque
     * @throws IOException       en cas d'erreur de lecture ou d'envoi
     */
    protected void sendAttachment(HttpServletResponse resp, ClaimAttachment attachment, Path file) throws IOException {
        if (!Files.isRegularFile(file)) throw new NotFoundException("Fichier introuvable.");
        String name = attachment.getFileName();
        String ascii = name.replaceAll("[^A-Za-z0-9._-]", "_");
        String utf8 = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setContentType(attachment.getMimeType());
        resp.setContentLengthLong(Files.size(file));
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Security-Policy", "sandbox");
        resp.setHeader("Content-Disposition", "inline; filename=\"" + ascii + "\"; filename*=UTF-8''" + utf8);
        Files.copy(file, resp.getOutputStream());
    }
}
