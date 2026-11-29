package com.assurcy2000.dto.request;

import com.assurcy2000.model.enums.ClaimType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Déclaration de sinistre ({@code client/claim-form.jsp}), déjà vérifiée et convertie par la
 * servlet ({@code Validation}).
 * <p>
 * {@code ClaimService} ne refait que les contrôles qui demandent la base (contrat du client,
 * actif, période).
 *
 * @param contractId      identifiant du contrat concerné
 * @param claimDate       date du sinistre
 * @param type            type de sinistre
 * @param description     description du sinistre
 * @param estimatedAmount montant estimé des dégâts
 */
public record DeclareClaimRequest(
        Long contractId,
        LocalDate claimDate,
        ClaimType type,
        String description,
        BigDecimal estimatedAmount) {
}
