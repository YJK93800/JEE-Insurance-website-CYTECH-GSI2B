package com.assurcy2000.service.exceptions;

/**
 * Échec de connexion : email ou mot de passe incorrect, ou compte désactivé.
 * <p>
 * Le message est affiché sur la page de connexion.
 */
public class AuthException extends RuntimeException {

    /**
     * @param message message affiché à l'utilisateur
     */
    public AuthException(String message) { super(message); }
}
