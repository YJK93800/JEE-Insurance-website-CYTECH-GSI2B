package com.assurcy2000.dao;

import com.assurcy2000.model.Claim;
import com.assurcy2000.model.enums.ClaimStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Accès aux sinistres ({@link Claim}).
 * <p>
 * Les requêtes de lecture chargent aussi le contrat, son client et l'agent du sinistre :
 * les pages les affichent après la fin de la transaction.
 */
public class ClaimDao extends BaseDao<Claim, Long> {

    /** Début des requêtes de lecture : sinistre + contrat + client + agent (facultatif). */
    private static final String SELECT =
            "select s from Claim s join fetch s.contract c join fetch c.client cl left join fetch s.agent a";

    /**
     * Crée le DAO des entités {@link Claim}.
     */
    public ClaimDao() { super(Claim.class); }

    /**
     * Cherche un sinistre avec son contrat, son client et son agent.
     *
     * @param id identifiant du sinistre
     * @return le sinistre, ou {@link Optional#empty()} s'il n'existe pas
     */
    @Override
    public Optional<Claim> findById(Long id) {
        return query(s -> s.createQuery(SELECT + " where s.id = :id", Claim.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    /**
     * Tous les sinistres, du plus récemment déclaré au plus ancien.
     *
     * @return tous les sinistres
     */
    @Override
    public List<Claim> findAll() {
        return query(s -> s.createQuery(SELECT + " order by s.declaredAt desc", Claim.class)
                .getResultList());
    }

    /**
     * Plus grand numéro de sinistre commençant par le préfixe, pour calculer le suivant.
     *
     * @param prefix début du numéro (ex. {@code "SIN-2026-"})
     * @return le numéro au plus grand compteur, ou {@link Optional#empty()} s'il n'y en a pas encore
     */
    public Optional<String> findMaxNumberWithPrefix(String prefix) {
        // Tri sur la valeur numérique du compteur, pas sur le texte : avec des largeurs différentes
        // (ex. "SIN-2026-0002" des données de démo et "SIN-2026-000003"), max() sur le texte se trompe
        // et renverrait toujours le même numéro suivant (doublon sur la colonne UNIQUE).
        return query(s -> s.createQuery(
                "select c.number from Claim c where c.number like :p"
                        + " order by cast(substring(c.number, :start) as Integer) desc", String.class)
                .setParameter("p", prefix + "%")
                .setParameter("start", prefix.length() + 1)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst());
    }

    /**
     * Nombre de sinistres d'un client, sans les charger.
     *
     * @param clientId identifiant du client
     * @return le nombre de sinistres
     */
    public long countByClient(Long clientId) {
        return query(s -> s.createQuery(
                "select count(s) from Claim s where s.contract.client.id = :clientId", Long.class)
                .setParameter("clientId", clientId)
                .getSingleResult());
    }

    /**
     * Sinistres d'un client, du plus récemment déclaré au plus ancien.
     *
     * @param clientId identifiant du client
     * @return les sinistres du client
     */
    public List<Claim> findByClient(Long clientId) {
        return query(s -> s.createQuery(SELECT + " where cl.id = :clientId order by s.declaredAt desc", Claim.class)
                .setParameter("clientId", clientId)
                .getResultList());
    }

    /**
     * Nombre de sinistres par statut ; chaque statut est présent, à 0 au besoin.
     *
     * @return nombre de sinistres pour chaque statut
     */
    public Map<ClaimStatus, Long> countByStatus() {
        return countByEnum(ClaimStatus.class, "status");
    }
}
