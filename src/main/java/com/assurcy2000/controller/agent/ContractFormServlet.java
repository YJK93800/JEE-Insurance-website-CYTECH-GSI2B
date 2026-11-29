package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.CreateContractRequest;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.ContractService;
import com.assurcy2000.service.GuaranteeService;
import com.assurcy2000.service.InsuranceTypeService;
import com.assurcy2000.service.UserService;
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
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Formulaire de contrat ({@code agent/contract-form.jsp}), création et modification.
 * <ul>
 *   <li>{@code GET  /agent/contracts/edit} : formulaire de création ;</li>
 *   <li>{@code GET  /agent/contracts/edit?id=12} : formulaire de modification, pré-rempli ;</li>
 *   <li>{@code POST /agent/contracts/edit} : création si {@code id} est vide, modification sinon.</li>
 * </ul>
 * Le statut ne se change pas ici, mais par les actions de la liste (activer, suspendre…),
 * voir {@link ContractActionServlet}.
 */
@WebServlet("/agent/contracts/edit")
public class ContractFormServlet extends BaseServlet {

    /** Service métier des contrats (création, modification). */
    private final ContractService contractService = new ContractService();
    /** Service des utilisateurs (liste des clients). */
    private final UserService userService = new UserService();
    /** Service des types d'assurance (types actifs). */
    private final InsuranceTypeService insuranceTypeService = new InsuranceTypeService();
    /** Service des garanties (garanties actives). */
    private final GuaranteeService guaranteeService = new GuaranteeService();

    /**
     * Affiche le formulaire de création, ou de modification si {@code id} est présent
     * (404 si le contrat est introuvable).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = contractId(req);
        Contract contract = id == null ? null : contractService.get(user(req), id); // 404 si introuvable
        showForm(req, resp, contract);
    }

    /**
     * Crée un contrat (si {@code id} est vide) ou modifie le contrat {@code id}.
     * <p>
     * Déroulement :
     * <ol>
     *   <li>la servlet vérifie les saisies (voir {@link #readForm}) ;</li>
     *   <li>le service vérifie ce qui demande la base (client, type, garanties du type,
     *       règles de modification) et enregistre le contrat ;</li>
     *   <li>en cas de succès, retour à la liste des contrats avec un message.</li>
     * </ol>
     * En cas d'erreur, le formulaire est réaffiché en 400 avec les erreurs et la saisie.
     *
     * @param req  requête HTTP (champs du formulaire de contrat)
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        Long id = contractId(req);
        Contract existing = id == null ? null : contractService.get(user, id); // 404 si introuvable

        // 1. Vérification des saisies par la servlet (consigne, section 4)
        Map<String, String> errors = new LinkedHashMap<>();
        CreateContractRequest form = readForm(req, errors);

        // 2. Le service vérifie ce qui demande la base (client, type, garanties du type, règles de modification)
        if (errors.isEmpty()) {
            try {
                if (existing == null) {
                    Contract created = contractService.create(user, form);
                    UserSession.success(req, "Contrat " + created.getNumber() + " créé (en attente).");
                } else {
                    Contract updated = contractService.update(user, id, form);
                    UserSession.success(req, "Contrat " + updated.getNumber() + " modifié.");
                }
                redirect(req, resp, "/agent/contracts");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }

        rejectForm(req, resp, errors);
        showForm(req, resp, existing); // la JSP réaffiche la saisie via param.xxx
    }

    /**
     * Lit l'identifiant du contrat à modifier.
     *
     * @param req requête HTTP
     * @return l'identifiant du contrat, ou {@code null} en création
     * @throws com.assurcy2000.service.exceptions.NotFoundException si l'id est présent mais invalide (→ 404)
     */
    private Long contractId(HttpServletRequest req) {
        return optionalIdParam(req, "id");
    }

    /**
     * Lit et vérifie les champs du formulaire de contrat.
     * <p>
     * Vérifie que le client, le type et les dates sont renseignés, que la date de fin est
     * après la date de début, que la prime (facultative) est un montant valide et qu'au
     * moins une garantie est choisie. Une prime vide signifie « prix de base du type »,
     * décidé par le service.
     *
     * @param req    requête HTTP (champs {@code clientId}, {@code insuranceTypeId}, {@code startDate},
     *               {@code endDate}, {@code premium}, {@code guaranteeIds})
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return les données du formulaire (à n'utiliser que si {@code errors} est vide)
     */
    private CreateContractRequest readForm(HttpServletRequest req, Map<String, String> errors) {
        Long clientId = Validation.requiredId(RequestParams.get(req, "clientId"), "clientId",
                "Choisissez un client.", errors);
        Long typeId = Validation.requiredId(RequestParams.get(req, "insuranceTypeId"), "insuranceTypeId",
                "Choisissez un type d'assurance.", errors);

        LocalDate start = Validation.requiredDate(RequestParams.get(req, "startDate"), "startDate", "La date de début", errors);
        LocalDate end = Validation.requiredDate(RequestParams.get(req, "endDate"), "endDate", "La date de fin", errors);
        if (start != null && end != null && !end.isAfter(start)) {
            errors.put("endDate", "La date de fin doit être après la date de début.");
        }

        // facultative : vide = prix de base du type (décidé par le service)
        BigDecimal premium = Validation.amount(RequestParams.get(req, "premium"), "premium", "La prime",
                Validation.PREMIUM_MAX, false, errors);

        Set<Long> guaranteeIds = Validation.ids(req.getParameterValues("guaranteeIds"),
                "guaranteeIds", "Garantie invalide.", errors);
        if (guaranteeIds.isEmpty()) errors.putIfAbsent("guaranteeIds", "Choisissez au moins une garantie.");

        return new CreateContractRequest(clientId, typeId, start, end, premium, guaranteeIds);
    }

    /**
     * Affiche le formulaire avec les listes de choix (clients, types actifs, garanties actives).
     * <ul>
     *   <li>Création ({@code contract} {@code null}) : dates par défaut, début aujourd'hui et
     *       fin un an plus tard moins un jour ;</li>
     *   <li>Modification : le contrat pré-remplit les champs ; client et type sont verrouillés
     *       s'il n'est plus {@code EN_ATTENTE}.</li>
     * </ul>
     * Les erreurs éventuelles ont déjà été posées par {@code rejectForm}.
     *
     * @param req      requête HTTP
     * @param resp     réponse HTTP
     * @param contract contrat à modifier, ou {@code null} en création
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void showForm(HttpServletRequest req, HttpServletResponse resp, Contract contract)
            throws ServletException, IOException {
        SessionUser user = user(req);
        req.setAttribute("contract", contract);
        req.setAttribute("identityLocked", contract != null && contract.getStatus() != ContractStatus.EN_ATTENTE);
        req.setAttribute("clients", userService.listClients(user));
        req.setAttribute("insuranceTypes", insuranceTypeService.listActive(user));
        req.setAttribute("guarantees", guaranteeService.listActive(user));
        LocalDate today = LocalDate.now();
        req.setAttribute("defaultStartDate", today);
        req.setAttribute("defaultEndDate", today.plusYears(1).minusDays(1));
        render(req, resp, Views.AGENT_CONTRACT);
    }
}
