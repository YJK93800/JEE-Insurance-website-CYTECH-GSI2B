package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Garanties du client connecté ({@code GET /client/guarantees}) : garanties de ses contrats
 * en cours (actifs, suspendus, en attente), contrat par contrat.
 */
@WebServlet("/client/guarantees")
public class ClientGuaranteesServlet extends BaseServlet {

    /** Service des contrats, qui fournit les contrats avec leurs garanties. */
    private final ContractService contractService = new ContractService();

    /**
     * Affiche les contrats en cours du client avec leurs garanties (attribut {@code contracts}).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("contracts", contractService.listOwnWithGuarantees(user(req)));
        render(req, resp, Views.CLIENT_GUARANTEES);
    }
}
