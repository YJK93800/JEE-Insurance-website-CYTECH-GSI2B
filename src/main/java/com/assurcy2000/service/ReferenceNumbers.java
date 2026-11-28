package com.assurcy2000.service;

import java.time.Year;
import java.util.Optional;
import java.util.function.Function;

/**
 * Numéros lisibles des contrats et des sinistres : PRÉFIXE-ANNÉE-COMPTEUR,
 * ex. CTR-2026-0001 ou SIN-2026-000001. Le compteur repart à 1 chaque année.
 * La contrainte UNIQUE de la colonne numero protège des doublons (deux créations simultanées).
 */
final class ReferenceNumbers {

    private ReferenceNumbers() {}

    /**
     * @param prefix        début du numéro, ex. "CTR-"
     * @param digits        largeur du compteur (complété par des zéros)
     * @param maxWithPrefix plus grand numéro existant qui commence par "PRÉFIXE-ANNÉE-" (requête du DAO)
     */
    static String next(String prefix, int digits, Function<String, Optional<String>> maxWithPrefix) {
        String yearPrefix = prefix + Year.now().getValue() + "-";
        int next = maxWithPrefix.apply(yearPrefix)
                .map(n -> Integer.parseInt(n.substring(yearPrefix.length())) + 1)
                .orElse(1);
        return yearPrefix + String.format("%0" + digits + "d", next);
    }
}
