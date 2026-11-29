package com.assurcy2000.dao;

import com.assurcy2000.model.AiMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Accès aux messages échangés entre les clients et l'assistant IA ({@link AiMessage}).
 */
public class AiMessageDao extends BaseDao<AiMessage, Long> {

    /**
     * Crée le DAO des entités {@link AiMessage}.
     */
    public AiMessageDao() { super(AiMessage.class); }

    /**
     * Derniers messages d'un client, remis dans l'ordre chronologique.
     * <p>
     * La requête prend les {@code limit} messages les plus récents (ordre décroissant),
     * puis la liste est inversée pour aller du plus ancien au plus récent.
     *
     * @param clientId identifiant du client
     * @param limit    nombre maximum de messages
     * @return les messages, du plus ancien au plus récent
     */
    public List<AiMessage> findRecentByClient(Long clientId, int limit) {
        List<AiMessage> latest = query(s -> s.createQuery(
                "select m from AiMessage m where m.client.id = :clientId order by m.sentAt desc, m.id desc", AiMessage.class)
                .setParameter("clientId", clientId)
                .setMaxResults(limit)
                .getResultList());
        List<AiMessage> ordered = new ArrayList<>(latest);
        Collections.reverse(ordered);
        return ordered;
    }
}
