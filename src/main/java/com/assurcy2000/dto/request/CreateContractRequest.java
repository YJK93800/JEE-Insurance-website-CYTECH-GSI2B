package com.assurcy2000.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Formulaire de contrat ({@code agent/contract-form.jsp}), déjà vérifié par la servlet.
 * <p>
 * Sert à la création ({@code ContractService.create}) et à la modification
 * ({@code ContractService.update}). Le numéro et le statut ({@code EN_ATTENTE}) sont décidés
 * par le serveur, pas par le formulaire.
 *
 * @param clientId        identifiant du client
 * @param insuranceTypeId identifiant du type d'assurance
 * @param startDate       date de début du contrat
 * @param endDate         date de fin du contrat (après la date de début)
 * @param premium         prime saisie ; {@code null} = prix de base du type d'assurance
 * @param guaranteeIds    identifiants des garanties choisies (au moins une)
 */
public record CreateContractRequest(
        Long clientId,
        Long insuranceTypeId,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal premium,
        Set<Long> guaranteeIds) {
}
