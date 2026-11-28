package com.assurcy2000.service.exceptions;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ValidationException extends RuntimeException {

    private final Map<String, String> errors;

    /**
     * Copie non modifiable qui garde l'ordre des erreurs (celui des champs du formulaire) :
     * la première erreur reste la première, ex. pour un message flash.
     * (Map.copyOf ne garantit aucun ordre.)
     */
    public ValidationException(Map<String, String> errors) {
        super("Données invalides : " + errors);
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public Map<String, String> getErrors() { return errors; }

    /** Premier message d'erreur (dans l'ordre des champs), pour un message flash ou une réponse JSON. */
    public String firstMessage() {
        return errors.isEmpty() ? "Données invalides." : errors.values().iterator().next();
    }
}
