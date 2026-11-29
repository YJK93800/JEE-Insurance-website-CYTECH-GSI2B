package com.assurcy2000.dto;

import com.assurcy2000.model.Claim;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.Payment;

import java.math.BigDecimal;
import java.util.List;

/**
 * Données du tableau de bord du client ({@code client/dashboard.jsp}), calculées par
 * {@code ClientDashboardService.forClient}.
 * <p>
 * Record lu tel quel par l'EL des JSP (EL 6, Tomcat 11) : {@code ${dashboard.lastClaim}}…
 *
 * @param recentContracts     derniers contrats du client, le plus récent d'abord
 * @param contractCount       nombre total de contrats, tous statuts confondus
 * @param activeContractCount nombre de contrats actifs
 * @param pendingContractCount nombre de contrats en attente
 * @param totalPremiums       somme des primes des contrats actifs
 * @param openClaimCount      nombre de sinistres encore en cours de traitement
 * @param lastClaim           dernier sinistre déclaré ({@code null} s'il n'y en a aucun)
 * @param nextPayment         prochaine échéance non payée ({@code null} s'il n'y en a aucune)
 * @param recentPayments      derniers paiements de l'historique, le plus récent d'abord
 */
public record ClientDashboard(List<Contract> recentContracts,
                              int contractCount, int activeContractCount, int pendingContractCount,
                              BigDecimal totalPremiums,
                              int openClaimCount, Claim lastClaim,
                              Payment nextPayment, List<Payment> recentPayments) {
}
