package com.assurcy2000.dao;

import com.assurcy2000.model.ClaimComment;

import java.util.List;

/**
 * Accès aux commentaires des sinistres ({@link ClaimComment}).
 */
public class ClaimCommentDao extends BaseDao<ClaimComment, Long> {

    /**
     * Crée le DAO des entités {@link ClaimComment}.
     */
    public ClaimCommentDao() { super(ClaimComment.class); }

    /**
     * Commentaires d'un sinistre, du plus ancien au plus récent, avec leur auteur chargé.
     *
     * @param claimId identifiant du sinistre
     * @return les commentaires du sinistre
     */
    public List<ClaimComment> findByClaim(Long claimId) {
        return query(s -> s.createQuery(
                "select m from ClaimComment m join fetch m.author where m.claim.id = :claimId order by m.createdAt, m.id",
                ClaimComment.class)
                .setParameter("claimId", claimId)
                .getResultList());
    }
}
