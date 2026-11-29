package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.service.HistoryService;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;


/**
 * Historique du client connecté ({@code GET /client/history}) : sa conversation avec
 * l'assistant et l'historique de ses demandes.
 */
@WebServlet("/client/history")
public class ClientHistoryServlet extends BaseServlet {

    /** Service qui fournit l'historique du client. */
    private final HistoryService historyService = new HistoryService();

    /**
     * Affiche l'historique du client : messages échangés avec l'assistant
     * (attribut {@code conversation}) et demandes effectuées (attribut {@code requests}).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        req.setAttribute("conversation", historyService.conversation(user));
        req.setAttribute("requests", historyService.requests(user));
        render(req, resp, Views.CLIENT_HISTORY);
    }
}
