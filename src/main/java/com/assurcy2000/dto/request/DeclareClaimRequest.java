package com.assurcy2000.dto.request;

import com.assurcy2000.model.enums.ClaimType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Déclaration de sinistre (client/claim-form.jsp), déjà vérifiée et convertie par la servlet (Validation).
 * ClaimService ne refait que les contrôles qui demandent la base (contrat du client, actif, période).
 */
public record DeclareClaimRequest(
        Long contractId,
        LocalDate claimDate,
        ClaimType type,
        String description,
        BigDecimal estimatedAmount) {
}
