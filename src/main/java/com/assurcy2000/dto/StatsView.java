package com.assurcy2000.dto;

import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.model.enums.ContractStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Statistiques affichées par {@code admin/stats.jsp} (administrateur et agent), calculées par
 * {@code StatsService}.
 * <p>
 * Record lu tel quel par l'EL des JSP (EL 6, Tomcat 11) : {@code ${stats.clientCount}}… Les
 * indicateurs dérivés (totaux, taux, maximums des barres) sont calculés par les méthodes du record.
 *
 * @param clientCount           nombre de clients
 * @param newClientCount        nombre de nouveaux clients ces 30 derniers jours
 * @param clientsByType         nombre de clients par type d'assurance (nom du type → nombre)
 * @param contractsByStatus     nombre de contrats par statut
 * @param claimsByStatus        nombre de sinistres par statut
 * @param activePremiums        somme des primes mensuelles des contrats actifs
 * @param paymentsReceived      somme des paiements encaissés
 * @param indemnitiesPaid       somme des indemnisations versées
 * @param averageProcessingDays délai moyen déclaration → indemnisation, en jours ;
 *                              {@code null} si aucun sinistre indemnisé
 * @param months                mois affichés sur l'axe des graphiques
 * @param revenueByMonth        paiements encaissés par mois
 * @param indemnitiesByMonth    indemnisations versées par mois
 * @param contractsByMonth      nombre de contrats commencés par mois
 */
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

    /** @return nombre de contrats actifs */
    public long activeContracts() { return contractsByStatus.getOrDefault(ContractStatus.ACTIF, 0L); }
    /** @return nombre de contrats expirés */
    public long expiredContracts() { return contractsByStatus.getOrDefault(ContractStatus.EXPIRE, 0L); }
    /** @return nombre de contrats résiliés */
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

    /** @return nombre de sinistres refusés */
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

    /**
     * @param counts compteurs par catégorie
     * @return la somme des compteurs
     */
    private static long sum(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    /**
     * @param counts compteurs par catégorie
     * @return le plus grand compteur, ou 0 si la map est vide
     */
    private static long max(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
    }
}
