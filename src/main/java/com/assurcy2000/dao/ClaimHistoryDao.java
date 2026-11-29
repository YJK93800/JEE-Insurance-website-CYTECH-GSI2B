package com.assurcy2000.dao;

import com.assurcy2000.model.ClaimHistory;

import java.util.List;

/**
 * Accès à l'historique des changements de statut des sinistres ({@link ClaimHistory}).
 */
public class ClaimHistoryDao extends BaseDao<ClaimHistory, Long> {

    /**
     * Crée le DAO des entités {@link ClaimHistory}.
     */
    public ClaimHistoryDao() { super(ClaimHistory.class); }

    /**
     * Historique d'un sinistre, du plus ancien au plus récent changement, avec l'auteur
     * de chaque changement (facultatif) chargé.
     *
     * @param claimId identifiant du sinistre
     * @return les entrées de l'historique
     */
    public List<ClaimHistory> findByClaim(Long claimId) {
        return query(s -> s.createQuery(
                "select h from ClaimHistory h left join fetch h.changedBy where h.claim.id = :claimId order by h.changedAt, h.id",
                ClaimHistory.class)
                .setParameter("claimId", claimId)
                .getResultList());
    }
}
