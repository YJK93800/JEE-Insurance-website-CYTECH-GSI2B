package com.assurcy2000.service.exceptions;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Données refusées : une ou plusieurs erreurs, chacune liée à un champ du formulaire.
 * <p>
 * La servlet affiche les messages sous les champs ({@code rejectForm}) et répond 400.
 */
public class ValidationException extends RuntimeException {

    /**
     * Erreurs : nom du champ → message, dans l'ordre du formulaire.
     */
    private final Map<String, String> errors;

    /**
     * Copie non modifiable qui garde l'ordre des erreurs (celui des champs du formulaire) :
     * la première erreur reste la première, ex. pour un message flash.
     * (Map.copyOf ne garantit aucun ordre.)
     *
     * @param errors erreurs : nom du champ → message
     */
    public ValidationException(Map<String, String> errors) {
        super("Données invalides : " + errors);
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    /**
     * @return les erreurs (non modifiables) : nom du champ → message
     */
    public Map<String, String> getErrors() { return errors; }

    /**
     * Premier message d'erreur (dans l'ordre des champs), pour un message flash ou une réponse JSON.
     *
     * @return le premier message, ou « Données invalides. » s'il n'y en a aucun
     */
    public String firstMessage() {
        return errors.isEmpty() ? "Données invalides." : errors.values().iterator().next();
    }
}
