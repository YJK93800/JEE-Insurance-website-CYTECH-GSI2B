package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.service.ClientDashboardService;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Tableau de bord du client connecté ({@code GET /client/dashboard}) : résumé de ses
 * contrats, sinistres et paiements.
 */
@WebServlet("/client/dashboard")
public class ClientDashboardServlet extends BaseServlet {

    /** Service qui rassemble les données du tableau de bord. */
    private final ClientDashboardService service = new ClientDashboardService();

    /**
     * Affiche le tableau de bord, calculé pour le client connecté (attribut {@code dashboard}).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Record lu tel quel par la JSP (EL 6, Tomcat 11) : ${dashboard.lastClaim}…
        req.setAttribute("dashboard", service.forClient(user(req)));
        render(req, resp, Views.CLIENT_DASHBOARD);
    }
}
