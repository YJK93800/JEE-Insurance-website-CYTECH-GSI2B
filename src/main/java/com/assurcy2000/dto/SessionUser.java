package com.assurcy2000.dto;

import com.assurcy2000.model.Role;
import com.assurcy2000.model.User;

import java.io.Serializable;

/**
 * Ce qu'on garde en session après la connexion (attribut "currentUser", voir UserSession.USER).
 * Pas l'entité User : elle contient le hash du mot de passe et elle est liée à Hibernate.
 * Dans les JSP : ${sessionScope.currentUser.firstName}, .lastName, .role, .client / .agent / .admin
 */
public record SessionUser(Long id, String firstName, String lastName, String email, String role)
        implements Serializable {

    public static SessionUser from(User u) {
        return new SessionUser(u.getId(), u.getFirstName(), u.getLastName(),
                u.getEmail(), u.getRole().getName());
    }

    /** Rôle de l'utilisateur, lisibles dans les JSP : ${currentUser.client}, ${currentUser.agent}, ${currentUser.admin}. */
    public boolean isClient() { return Role.CLIENT.equals(role); }
    public boolean isAgent() { return Role.AGENT.equals(role); }
    public boolean isAdmin() { return Role.ADMIN.equals(role); }

    /** Page d'accueil de l'espace correspondant au rôle (même logique que index.jsp). */
    public String homePath() {
        return switch (role) {
            case Role.ADMIN -> "/admin/stats";
            case Role.AGENT -> "/agent/claims";
            default -> "/client/dashboard";

        };
    }
}