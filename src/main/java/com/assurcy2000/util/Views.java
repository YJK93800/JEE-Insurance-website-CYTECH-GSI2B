package com.assurcy2000.util;

/**
 * Chemins des JSP, au même endroit : une servlet appelle {@code render(req, resp, Views.LOGIN)}
 * plutôt que d'écrire le chemin à la main.
 * <p>
 * Les JSP sont sous {@code /WEB-INF/views/} : le navigateur ne peut pas les ouvrir directement,
 * il doit passer par une servlet.
 */
public final class Views {
    /**
     * Dossier des JSP.
     */
    private static final String BASE = "/WEB-INF/views/";

    /**
     * Vue {@code auth/login.jsp}.
     */
    public static final String LOGIN = BASE + "auth/login.jsp";
    /**
     * Vue {@code auth/register.jsp}.
     */
    public static final String REGISTER = BASE + "auth/register.jsp";

    /**
     * Vue {@code common/profile.jsp}.
     */
    public static final String PROFILE = BASE + "common/profile.jsp";

    /**
     * Vue {@code client/contracts.jsp}.
     */
    public static final String CLIENT_CONTRACTS = BASE + "client/contracts.jsp";
    /**
     * Vue {@code client/contract-detail.jsp}.
     */
    public static final String CLIENT_CONTRACT = BASE + "client/contract-detail.jsp";
    /**
     * Vue {@code client/claims.jsp}.
     */
    public static final String CLIENT_CLAIMS = BASE + "client/claims.jsp";
    /**
     * Vue {@code client/claim-detail.jsp}.
     */
    public static final String CLIENT_CLAIM = BASE + "client/claim-detail.jsp";
    /**
     * Vue {@code client/claim-form.jsp}.
     */
    public static final String CLIENT_CLAIM_FORM = BASE + "client/claim-form.jsp";
    /**
     * Vue {@code client/payments.jsp}.
     */
    public static final String CLIENT_PAYMENTS = BASE + "client/payments.jsp";
    /**
     * Vue {@code client/guarantees.jsp}.
     */
    public static final String CLIENT_GUARANTEES = BASE + "client/guarantees.jsp";
    /**
     * Vue {@code client/assistant.jsp}.
     */
    public static final String CLIENT_ASSISTANT = BASE + "client/assistant.jsp";
    /**
     * Vue {@code client/history.jsp}.
     */
    public static final String CLIENT_HISTORY = BASE + "client/history.jsp";
    /**
     * Vue {@code client/dashboard.jsp}.
     */
    public static final String CLIENT_DASHBOARD = BASE + "client/dashboard.jsp";

    /**
     * Vue {@code agent/clients.jsp}.
     */
    public static final String AGENT_CLIENTS = BASE + "agent/clients.jsp";
    /**
     * Vue {@code agent/contracts.jsp}.
     */
    public static final String AGENT_CONTRACTS = BASE + "agent/contracts.jsp";
    /**
     * Vue {@code agent/contract-form.jsp}.
     */
    public static final String AGENT_CONTRACT = BASE + "agent/contract-form.jsp";
    /**
     * Vue {@code agent/contract-detail.jsp}.
     */
    public static final String AGENT_CONTRACT_DETAIL = BASE + "agent/contract-detail.jsp";
    /**
     * Vue {@code agent/contract-terminate.jsp}.
     */
    public static final String AGENT_CONTRACT_TERMINATE = BASE + "agent/contract-terminate.jsp";
    /**
     * Vue {@code agent/claims.jsp}.
     */
    public static final String AGENT_CLAIMS = BASE + "agent/claims.jsp";
    /**
     * Vue {@code agent/payments.jsp}.
     */
    public static final String AGENT_PAYMENTS = BASE + "agent/payments.jsp";
    /**
     * Vue {@code agent/guarantees.jsp}.
     */
    public static final String AGENT_GUARANTEES = BASE + "agent/guarantees.jsp";

    /**
     * Vue {@code admin/users.jsp}.
     */
    public static final String ADMIN_USERS = BASE + "admin/users.jsp";
    /**
     * Vue {@code admin/user-edit.jsp}.
     */
    public static final String ADMIN_USER_EDIT = BASE + "admin/user-edit.jsp";
    /**
     * Vue {@code admin/types.jsp}.
     */
    public static final String ADMIN_TYPES = BASE + "admin/types.jsp";
    /**
     * Vue {@code admin/stats.jsp}.
     */
    public static final String STATS = BASE + "admin/stats.jsp";



    /**
     * Classe de constantes : pas d'instance.
     */
    private Views() { }
}
