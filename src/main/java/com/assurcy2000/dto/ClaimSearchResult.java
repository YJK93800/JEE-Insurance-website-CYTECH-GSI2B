package com.assurcy2000.dto;

import com.assurcy2000.model.Claim;
import com.assurcy2000.model.enums.ClaimStatus;

import java.util.List;
import java.util.Map;

/**
 * Liste des sinistres de l'agent / l'admin ({@code agent/claims.jsp}), calculée par
 * {@code ClaimService.search}.
 *
 * @param claims        sinistres qui correspondent à la recherche ET au statut choisi (affichés dans le tableau)
 * @param status        statut choisi dans les onglets, {@code null} pour « Tous »
 * @param total         nombre de sinistres qui correspondent à la recherche, tous statuts confondus (onglet « Tous »)
 * @param countByStatus même chose par statut (compteur de chaque onglet) ; chaque statut est présent, 0 au besoin
 */
public record ClaimSearchResult(List<Claim> claims, ClaimStatus status, int total,
                                Map<ClaimStatus, Long> countByStatus) {
}
