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

    // ------------------------------------------------ indicateurs dérivés, affichés par admin/stats.jsp

    /** Nombre total de contrats, tous statuts confondus. */
    public long contractTotal() { return sum(contractsByStatus); }

    public long activeContracts() { return contractsByStatus.getOrDefault(ContractStatus.ACTIF, 0L); }
    public long expiredContracts() { return contractsByStatus.getOrDefault(ContractStatus.EXPIRE, 0L); }
    public long terminatedContracts() { return contractsByStatus.getOrDefault(ContractStatus.RESILIE, 0L); }

    /** Plus grand nombre de clients pour un type d'assurance (largeur à 100 % des barres). */
    public long maxClientsByType() { return max(clientsByType); }

    /** Nombre total de sinistres déclarés, tous statuts confondus. */
    public long claimTotal() { return sum(claimsByStatus); }

    /** Plus grand nombre de sinistres pour un statut (largeur à 100 % des barres). */
    public long maxClaimsByStatus() { return max(claimsByStatus); }

    /** Sinistres acceptés, y compris ceux déjà indemnisés. */
    public long acceptedClaims() {
        return claimsByStatus.getOrDefault(ClaimStatus.ACCEPTE, 0L) + claimsByStatus.getOrDefault(ClaimStatus.INDEMNISE, 0L);
    }

    public long refusedClaims() { return claimsByStatus.getOrDefault(ClaimStatus.REFUSE, 0L); }

    /** Part des sinistres acceptés parmi ceux qui sont tranchés (acceptés ou refusés) ; null si aucun n'est tranché. */
    public Double acceptanceRate() {
        long decided = acceptedClaims() + refusedClaims();
        return decided == 0 ? null : (double) acceptedClaims() / decided;
    }

    /** Ratio sinistres / primes : indemnisations versées ÷ paiements encaissés ; null si rien n'est encaissé. */
    public Double lossRatio() {
        return paymentsReceived == null || paymentsReceived.signum() == 0 ? null
                : indemnitiesPaid.doubleValue() / paymentsReceived.doubleValue();
    }

    private static long sum(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    private static long max(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
    }
}
