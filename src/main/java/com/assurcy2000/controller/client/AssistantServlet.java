package com.assurcy2000.controller.client;

import com.assurcy2000.ai.AiClient;
import com.assurcy2000.ai.GeminiAiClient;
import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.security.Permission;
import com.assurcy2000.security.Policy;
import com.assurcy2000.service.AssistantService;
import com.assurcy2000.service.exceptions.ForbiddenException;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.Views;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

/**
 * Assistant virtuel (IA) de l'espace client.
 * <ul>
 *   <li>{@code GET  /client/assistant} : page de discussion avec l'assistant ;</li>
 *   <li>{@code POST /client/assistant/message} : envoie un message et renvoie la réponse en JSON.</li>
 * </ul>
 * Le message est envoyé en JSON ({@code {"message": "..."}}) par {@code assistant.js} ;
 * la réponse est {@code {"reply": "..."}} en cas de succès, {@code {"error": "..."}} sinon.
 * Un client ne peut pas envoyer plus d'un message toutes les {@value #MIN_INTERVAL_MS} ms.
 */
@WebServlet({"/client/assistant", "/client/assistant/message"})
public class AssistantServlet extends BaseServlet {

    /** Chemin de la route qui reçoit les messages (POST uniquement). */
    private static final String MESSAGE_PATH = "/client/assistant/message";
    /** Taille maximale du corps JSON d'un message, en octets. */
    private static final int MAX_BODY_BYTES = 4096;
    /** Délai minimal entre deux messages d'une même session, en millisecondes. */
    private static final long MIN_INTERVAL_MS = 2000;
    /** Attribut de session qui mémorise l'heure du dernier message accepté. */
    private static final String LAST_CALL = "assistantLastCall";
    /** Lecture et écriture du JSON (Jackson). */
    private static final ObjectMapper JSON = new ObjectMapper();

    /** Client Gemini partagé par tous les messages, fermé dans destroy(). */
    private final GeminiAiClient gemini = new GeminiAiClient();
    /** Service métier de l'assistant : construit le contexte du client et interroge Gemini. */
    private final AssistantService assistant = new AssistantService(gemini);

    /**
     * Appelé par Tomcat à l'arrêt ou au redéploiement de l'application :
     * libère le client Gemini.
     */
    @Override
    public void destroy() {
        gemini.close();
    }

    /**
     * Affiche la page de l'assistant avec un résumé de la situation du client
     * (attribut {@code overview}).
     * <p>
     * Un GET sur la route des messages est refusé en 405 (seul POST est accepté).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (isMessageRoute(req)) {
            resp.setHeader("Allow", "POST");
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        // Record lu tel quel par la JSP (EL 6, Tomcat 11) : ${overview.contractCount}…
        req.setAttribute("overview", assistant.overview(user(req)));
        render(req, resp, Views.CLIENT_ASSISTANT);
    }

    /**
     * Reçoit un message du client et renvoie la réponse de l'assistant en JSON.
     * <p>
     * Codes de réponse possibles :
     * <ul>
     *   <li>200 : réponse de l'assistant ({@code reply}) ;</li>
     *   <li>400 : message absent, trop long, JSON invalide ou refusé par le service ;</li>
     *   <li>403 : utilisateur sans la permission {@link Permission#AI_ASSISTANT} ;</li>
     *   <li>405 : POST sur la page elle-même au lieu de la route des messages ;</li>
     *   <li>429 : messages envoyés trop vite ;</li>
     *   <li>502 : échec de l'appel à Gemini (réseau, délai dépassé…) ;</li>
     *   <li>503 : assistant non configuré (clé d'API absente).</li>
     * </ul>
     * Les erreurs 403 / 404 sont relancées pour être converties par {@link BaseServlet}.
     *
     * @param req  requête HTTP dont le corps contient {@code {"message": "..."}}
     * @param resp réponse HTTP (JSON)
     * @throws IOException en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!isMessageRoute(req)) {
            resp.setHeader("Allow", "GET");
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        SessionUser user = user(req);
        Policy.require(user, Permission.AI_ASSISTANT);

        String message = readMessage(req);
        if (message == null) {
            json(resp, HttpServletResponse.SC_BAD_REQUEST, "error", "Message invalide.");
            return;
        }
        if (tooFast(req)) {
            json(resp, 429, "error", "Merci de patienter quelques secondes entre deux messages.");
            return;
        }

        try {
            json(resp, HttpServletResponse.SC_OK, "reply", assistant.ask(user, message));
        } catch (ValidationException e) {
            json(resp, HttpServletResponse.SC_BAD_REQUEST, "error", e.firstMessage());
        } catch (AiClient.NotConfiguredException e) {
            getServletContext().log("Assistant IA : " + e.getMessage());
            json(resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "error",
                    "L'assistant n'est pas encore disponible.");
        } catch (ForbiddenException | NotFoundException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            getServletContext().log("Assistant IA : échec", e);
            json(resp, HttpServletResponse.SC_BAD_GATEWAY, "error",
                    "L'assistant est indisponible pour le moment. Réessayez plus tard.");
        }
    }

    /**
     * Indique si la requête vise la route des messages ({@value #MESSAGE_PATH}).
     *
     * @param req requête HTTP
     * @return {@code true} pour la route des messages, {@code false} pour la page
     */
    private static boolean isMessageRoute(HttpServletRequest req) {
        return MESSAGE_PATH.equals(req.getServletPath());
    }

    /**
     * Lit le message envoyé dans le corps JSON de la requête.
     * <p>
     * Au plus {@value #MAX_BODY_BYTES} + 1 octets sont lus, pour détecter un
     * corps trop long sans tout charger en mémoire.
     *
     * @param req requête HTTP
     * @return le texte du champ {@code message}, ou {@code null} si le corps est
     *         vide, trop long, n'est pas du JSON valide ou ne contient pas de
     *         champ {@code message} de type texte
     * @throws IOException en cas d'erreur de lecture du corps
     */
    private static String readMessage(HttpServletRequest req) throws IOException {
        byte[] body = req.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length == 0 || body.length > MAX_BODY_BYTES) return null;
        try {
            JsonNode message = JSON.readTree(body).get("message");
            return message != null && message.isTextual() ? message.asText() : null;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Limite le rythme des messages : un message au plus toutes les
     * {@value #MIN_INTERVAL_MS} ms par session.
     * <p>
     * Si le message est accepté, son heure est mémorisée en session.
     *
     * @param req requête HTTP
     * @return {@code true} si le message précédent est trop récent (message refusé)
     */
    private static boolean tooFast(HttpServletRequest req) {
        HttpSession session = req.getSession();
        long now = System.currentTimeMillis();
        Long last = (Long) session.getAttribute(LAST_CALL);
        if (last != null && now - last < MIN_INTERVAL_MS) return true;
        session.setAttribute(LAST_CALL, now);
        return false;
    }

    /**
     * Écrit une réponse JSON de la forme {@code {"clé": "valeur"}}.
     *
     * @param resp   réponse HTTP
     * @param status code HTTP à renvoyer
     * @param key    nom du champ ({@code "reply"} ou {@code "error"})
     * @param value  contenu du champ
     * @throws IOException en cas d'erreur d'écriture
     */
    private static void json(HttpServletResponse resp, int status, String key, String value) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(JSON.writeValueAsString(Map.of(key, value)));
    }
}