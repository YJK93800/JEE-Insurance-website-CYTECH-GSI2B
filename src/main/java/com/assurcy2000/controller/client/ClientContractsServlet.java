package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Contrats du client connecté (consultation seule).
 * <ul>
 *   <li>{@code GET /client/contracts} : mes contrats ;</li>
 *   <li>{@code GET /client/contracts?status=ACTIF} : mes contrats filtrés par statut (onglets) ;</li>
 *   <li>{@code GET /client/contracts?id=12} : détail d'un contrat (404 si ce n'est pas le mien).</li>
 * </ul>
 */
@WebServlet("/client/contracts")
public class ClientContractsServlet extends BaseServlet {

    /** Service métier des contrats. */
    private final ContractService contractService = new ContractService();

    /**
     * Affiche la liste des contrats du client, éventuellement filtrée par statut,
     * ou le détail d'un contrat si le paramètre {@code id} est présent.
     * <p>
     * Pour la liste, le nombre total de contrats ({@code totalCount}) est toujours celui
     * de tous les contrats, quel que soit le filtre choisi.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (req.getParameter("id") == null) {
            List<Contract> all = contractService.listFor(user(req));
            ContractStatus status = RequestParams.optionalEnum(req, "status", ContractStatus.class); // null = « Tous »
            req.setAttribute("contracts", status == null ? all
                    : all.stream().filter(c -> c.getStatus() == status).toList());
            req.setAttribute("statuses", ContractStatus.values());
            req.setAttribute("selectedStatus", status);
            req.setAttribute("totalCount", all.size());
            render(req, resp, Views.CLIENT_CONTRACTS);
        } else {
            req.setAttribute("contract", contractService.get(user(req), idParam(req, "id")));
            render(req, resp, Views.CLIENT_CONTRACT);
        }
    }
}
