package com.assurcy2000.dto.request;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Saisie du formulaire de type d'assurance ({@code admin/types.jsp}), déjà nettoyée par la
 * servlet ({@code Validation}).
 *
 * @param name         nom du type
 * @param description  description du type
 * @param basePrice    prix de base
 * @param guaranteeIds garanties cochées (proposées à la souscription d'un contrat de ce type)
 */
public record InsuranceTypeRequest(String name, String description, BigDecimal basePrice, Set<Long> guaranteeIds) {
    /**
     * Constructeur compact : remplace {@code guaranteeIds} {@code null} par un ensemble vide
     * et en fait une copie non modifiable.
     */
    public InsuranceTypeRequest {
        guaranteeIds = guaranteeIds == null ? Set.of() : Set.copyOf(guaranteeIds);
    }
}
