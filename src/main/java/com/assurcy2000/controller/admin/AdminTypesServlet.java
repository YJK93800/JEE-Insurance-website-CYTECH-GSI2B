package com.assurcy2000.controller.admin;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.request.InsuranceTypeRequest;
import com.assurcy2000.model.InsuranceType;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.InsuranceTypeService;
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
import java.util.Set;

/**
 * Types d'assurance, gérés par l'administrateur (section 2.3).
 * <ul>
 *   <li>{@code GET  /admin/types[?id=2]} : liste + formulaire (création, ou modification du type 2) ;</li>
 *   <li>{@code POST /admin/types} avec {@code action=save} : création si {@code id} est vide, sinon
 *       modification ; champs {@code name}, {@code description}, {@code basePrice},
 *       {@code guaranteeIds} (plusieurs valeurs) ;</li>
 *   <li>{@code POST /admin/types} avec {@code action=active}, {@code id} et {@code value=true|false} :
 *       activer / désactiver le type ;</li>
 *   <li>{@code POST /admin/types} avec {@code action=delete} et {@code id} : suppression,
 *       refusée si des contrats utilisent ce type.</li>
 * </ul>
 */
@WebServlet("/admin/types")
public class AdminTypesServlet extends BaseServlet {

    /** Service métier des types d'assurance. */
    private final InsuranceTypeService typeService = new InsuranceTypeService();

    /**
     * Affiche la liste des types et le formulaire : création par défaut,
     * modification du type {@code id} si ce paramètre est présent.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, user(req), optionalIdParam(req, "id"));
    }

    /**
     * Aiguille les formulaires selon le champ {@code action} : {@code active}
     * (activation / désactivation), {@code delete} (suppression) ; toute autre valeur
     * enregistre le type (création ou modification).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);
        switch (RequestParams.get(req, "action")) {
            case "active" -> setActive(req, resp, user);
            case "delete" -> delete(req, resp, user);
            default -> save(req, resp, user);
        }
    }

    /**
     * Crée ou modifie un type d'assurance.
     * <p>
     * La servlet vérifie les saisies (nom, description, prix de base, garanties), puis le
     * service vérifie que le nom est unique et que les garanties existent. En cas de succès,
     * redirection vers la liste avec un message ; sinon, le formulaire est réaffiché en 400
     * avec les erreurs.
     *
     * @param req  requête HTTP (champs {@code id}, {@code name}, {@code description},
     *             {@code basePrice}, {@code guaranteeIds})
     * @param resp réponse HTTP
     * @param user administrateur connecté
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void save(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        Long id = optionalIdParam(req, "id");

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        String name = Validation.insuranceTypeName(RequestParams.get(req, "name"), errors);
        String description = Validation.description(RequestParams.get(req, "description"), errors);
        BigDecimal basePrice = Validation.amount(RequestParams.get(req, "basePrice"),
                "basePrice", "Le prix de base", Validation.BASE_PRICE_MAX, true, errors);
        Set<Long> guaranteeIds = Validation.ids(req.getParameterValues("guaranteeIds"),
                "guaranteeIds", "Garantie invalide.", errors);

        // 2. Le service vérifie le nom unique et que les garanties existent
        if (errors.isEmpty()) {
            InsuranceTypeRequest form = new InsuranceTypeRequest(name, description, basePrice, guaranteeIds);
            try {
                InsuranceType t = id == null ? typeService.create(user, form) : typeService.update(user, id, form);
                UserSession.success(req, "Type « " + t.getName() + " » " + (id == null ? "créé." : "enregistré."));
                redirect(req, resp, "/admin/types");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        rejectForm(req, resp, errors);
        show(req, resp, user, id);
    }

    /**
     * Active ou désactive un type d'assurance, puis revient à la liste avec un message.
     * <p>
     * Un type désactivé n'est plus proposé pour un nouveau contrat. Seule la valeur
     * {@code "true"} active le type ; toute autre valeur le désactive.
     *
     * @param req  requête HTTP (paramètres {@code id} et {@code value})
     * @param resp réponse HTTP
     * @param user administrateur connecté
     * @throws IOException en cas d'erreur lors de la redirection
     */
    private void setActive(HttpServletRequest req, HttpServletResponse resp, SessionUser user) throws IOException {
        boolean active = Boolean.parseBoolean(RequestParams.get(req, "value"));
        InsuranceType t = typeService.setActive(user, idParam(req, "id"), active);
        UserSession.success(req, "Type « " + t.getName() + " » "
                + (active ? "activé." : "désactivé : il n'est plus proposé pour un nouveau contrat."));
        redirect(req, resp, "/admin/types");
    }

    /**
     * Supprime un type d'assurance, puis revient à la liste avec un message de succès
     * ou d'erreur (suppression refusée si des contrats utilisent ce type).
     *
     * @param req  requête HTTP (paramètre {@code id})
     * @param resp réponse HTTP
     * @param user administrateur connecté
     * @throws IOException en cas d'erreur lors de la redirection
     */
    private void delete(HttpServletRequest req, HttpServletResponse resp, SessionUser user) throws IOException {
        try {
            String name = typeService.delete(user, idParam(req, "id"));
            UserSession.success(req, "Type « " + name + " » supprimé.");
        } catch (ValidationException e) {
            UserSession.error(req, e.firstMessage());
        }
        redirect(req, resp, "/admin/types");
    }

    /**
     * Affiche la liste des types, les garanties proposées et le formulaire.
     * <p>
     * Les erreurs éventuelles ont déjà été posées par {@code rejectForm}.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user administrateur connecté
     * @param id   type en cours de modification ({@code null} = formulaire de création ;
     *             404 si le type est inconnu)
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void show(HttpServletRequest req, HttpServletResponse resp, SessionUser user, Long id)
            throws ServletException, IOException {
        req.setAttribute("types", typeService.listForAdmin(user));
        req.setAttribute("guarantees", typeService.guaranteeChoices(user));
        if (id != null) req.setAttribute("type", typeService.get(user, id)); // 404 si inconnu
        render(req, resp, Views.ADMIN_TYPES);
    }
}
