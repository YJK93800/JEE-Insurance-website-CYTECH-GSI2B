package com.assurcy2000.dao;

import com.assurcy2000.model.ClaimAttachment;

import java.util.List;

/**
 * Accès aux pièces justificatives des sinistres ({@link ClaimAttachment}).
 */
public class ClaimAttachmentDao extends BaseDao<ClaimAttachment, Long> {

    /**
     * Crée le DAO des entités {@link ClaimAttachment}.
     */
    public ClaimAttachmentDao() { super(ClaimAttachment.class); }

    /**
     * Pièces justificatives d'un sinistre, dans l'ordre d'ajout.
     *
     * @param claimId identifiant du sinistre
     * @return les pièces, de la plus ancienne à la plus récente
     */
    public List<ClaimAttachment> findByClaim(Long claimId) {
        return query(s -> s.createQuery(
                "select a from ClaimAttachment a where a.claim.id = :claimId order by a.addedAt, a.id", ClaimAttachment.class)
                .setParameter("claimId", claimId)
                .getResultList());
    }

    /**
     * Nombre de pièces justificatives d'un sinistre, sans les charger.
     *
     * @param claimId identifiant du sinistre
     * @return le nombre de pièces
     */
    public long countByClaim(Long claimId) {
        return query(s -> s.createQuery(
                "select count(a) from ClaimAttachment a where a.claim.id = :claimId", Long.class)
                .setParameter("claimId", claimId)
                .getSingleResult());
    }
}
