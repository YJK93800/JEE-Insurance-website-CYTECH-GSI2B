package com.assurcy2000.dto;

import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.model.enums.ContractStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record StatsView(
        long clientCount,
        long newClientCount,
        Map<String, Long> clientsByType,
        Map<ContractStatus, Long> contractsByStatus,
        Map<ClaimStatus, Long> claimsByStatus,
        BigDecimal activePremiums,
        BigDecimal paymentsReceived,
        BigDecimal indemnitiesPaid,
        BigDecimal averageProcessingDays,
        List<String> months,
        Map<String, BigDecimal> revenueByMonth,
        Map<String, BigDecimal> indemnitiesByMonth,
        Map<String, Long> contractsByMonth) {
    // Record lu tel quel par l'EL des JSP (EL 6, Tomcat 11) : ${stats.clientCount}…
    // averageProcessingDays : délai moyen déclaration → indemnisation, en jours ; null si aucun sinistre indemnisé.
}
