package com.assurcy2000.dto;

import com.assurcy2000.model.Role;
import com.assurcy2000.model.User;

import java.io.Serializable;

/**
 * Ce qu'on garde en session après la connexion (attribut {@code "currentUser"}, voir
 * {@code UserSession.USER}).
 * <p>
 * Pas l'entité {@link User} : elle contient le hash du mot de passe et elle est liée à Hibernate.
 * Dans les JSP : {@code ${sessionScope.currentUser.firstName}}, {@code .lastName}, {@code .role},
 * {@code .client} / {@code .agent} / {@code .admin}.
 *
 * @param id        identifiant de l'utilisateur
 * @param firstName prénom
 * @param lastName  nom
 * @param email     email
 * @param role      nom du rôle ({@link Role#CLIENT}, {@link Role#AGENT} ou {@link Role#ADMIN})
 */
public record SessionUser(Long id, String firstName, String lastName, String email, String role)
        implements Serializable {

    /**
     * Construit l'utilisateur de session à partir de l'entité.
     *
     * @param u utilisateur chargé depuis la base
     * @return l'utilisateur à garder en session
     */
    public static SessionUser from(User u) {
        return new SessionUser(u.getId(), u.getFirstName(), u.getLastName(),
                u.getEmail(), u.getRole().getName());
    }

    /**
     * Rôle de l'utilisateur, lisible dans les JSP : {@code ${currentUser.client}}.
     *
     * @return {@code true} si l'utilisateur est un client
     */
    public boolean isClient() { return Role.CLIENT.equals(role); }
    /**
     * Lisible dans les JSP : {@code ${currentUser.agent}}.
     *
     * @return {@code true} si l'utilisateur est un agent
     */
    public boolean isAgent() { return Role.AGENT.equals(role); }
    /**
     * Lisible dans les JSP : {@code ${currentUser.admin}}.
     *
     * @return {@code true} si l'utilisateur est un administrateur
     */
    public boolean isAdmin() { return Role.ADMIN.equals(role); }

    /**
     * Page d'accueil de l'espace correspondant au rôle (même logique que {@code index.jsp}).
     *
     * @return {@code /admin/stats} pour un administrateur, {@code /agent/claims} pour un agent,
     *         {@code /client/dashboard} sinon
     */
    public String homePath() {
        return switch (role) {
            case Role.ADMIN -> "/admin/stats";
            case Role.AGENT -> "/agent/claims";
            default -> "/client/dashboard";

        };
    }
}