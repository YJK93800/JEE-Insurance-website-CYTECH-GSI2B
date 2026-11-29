package com.assurcy2000.service.exceptions;

/**
 * Ressource introuvable, ou que l'utilisateur n'a pas le droit de voir ; convertie en réponse 404
 * par {@code BaseServlet}.
 */
public class NotFoundException extends RuntimeException {
    /**
     * @param message message d'erreur (ex. « Contrat introuvable. »)
     */
    public NotFoundException(String message) { super(message); }
}
