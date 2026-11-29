package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.ContractSearchRequest;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.service.InsuranceTypeService;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Liste, recherche et détail des contrats.
 * <ul>
 *   <li>{@code GET /agent/contracts?q=…&status=ACTIF&type=3} : liste (agent : avec les actions) ;</li>
 *   <li>{@code GET /agent/contracts?id=12} : détail d'un contrat ;</li>
 *   <li>{@code GET /admin/contracts[?id=12]} : admin, mêmes pages en consultation seule.</li>
 * </ul>
 * Créer / modifier : {@link ContractFormServlet} ; activer, suspendre, résilier, renouveler :
 * {@link ContractActionServlet}.
 */
@WebServlet({"/agent/contracts", "/admin/contracts"})
public class AgentContractsServlet extends BaseServlet {

    /** Service métier des contrats. */
    private final ContractService contractService = new ContractService();
    /** Service des types d'assurance (liste du filtre par type). */
    private final InsuranceTypeService insuranceTypeService = new InsuranceTypeService();

    /**
     * Affiche le détail d'un contrat si {@code id} est présent (avec son éventuel
     * renouvellement), sinon la liste des contrats.
     * <p>
     * La liste est filtrée par la recherche {@code q}, le statut {@code status} et le
     * type {@code type} ; un filtre vide ou invalide est simplement ignoré.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);

        // ?id=12 : détail d'un contrat (404 s'il n'existe pas)
        Long id = optionalIdParam(req, "id");
        if (id != null) {
            req.setAttribute("contract", contractService.get(user, id));
            req.setAttribute("renewal", contractService.findRenewal(user, id).orElse(null));
            render(req, resp, Views.AGENT_CONTRACT_DETAIL);
            return;
        }

        // Filtres de recherche : un filtre vide ou invalide est simplement ignoré
        ContractSearchRequest criteria = new ContractSearchRequest(
                RequestParams.get(req, "q"),
                RequestParams.optionalEnum(req, "status", ContractStatus.class),
                RequestParams.optionalLong(req, "type"));

        req.setAttribute("contracts", contractService.search(user, criteria));
        req.setAttribute("statuses", ContractStatus.values());
        req.setAttribute("insuranceTypes", insuranceTypeService.listAll(user));
        render(req, resp, Views.AGENT_CONTRACTS);
    }
}
