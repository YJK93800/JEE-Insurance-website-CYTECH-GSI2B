package com.assurcy2000.service.exceptions;

/**
 * L'utilisateur n'a pas le droit de faire cette action ; convertie en réponse 403 par
 * {@code BaseServlet}.
 */
public class ForbiddenException extends RuntimeException {
    /**
     * Crée l'exception avec le message « Accès refusé. ».
     */
    public ForbiddenException() { super("Accès refusé."); }
    /**
     * @param message message d'erreur
     */
    public ForbiddenException(String message) { super(message); }
}
