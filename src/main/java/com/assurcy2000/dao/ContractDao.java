package com.assurcy2000.dao;

import com.assurcy2000.dto.request.ContractSearchRequest;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.enums.ContractStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Accès aux contrats ({@link Contract}).
 * <p>
 * Les requêtes de lecture chargent aussi le client, le type d'assurance et l'agent du contrat :
 * les pages les affichent après la fin de la transaction.
 */
public class ContractDao extends BaseDao<Contract, Long> {


    /** Début des requêtes de lecture : contrat + client + type d'assurance + agent (facultatif). */
    private static final String SELECT =
            "select c from Contract c join fetch c.client cl join fetch c.insuranceType t left join fetch c.agent a";

    /**
     * Crée le DAO des entités {@link Contract}.
     */
    public ContractDao() { super(Contract.class); }


    /**
     * Contrat avec ses garanties, les garanties proposées par son type et le contrat qu'il renouvelle :
     * les pages de détail et de modification les affichent après la fin de la transaction
     * (sinon {@code LazyInitializationException} → erreur 500).
     *
     * @param id identifiant du contrat
     * @return le contrat, ou {@link Optional#empty()} s'il n'existe pas
     */
    @Override
    public Optional<Contract> findById(Long id) {
        return query(s -> s.createQuery(SELECT + " left join fetch c.guarantees left join fetch t.guarantees left join fetch c.previousContract"
                        + " where c.id = :id", Contract.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    /**
     * Tous les contrats, du plus récent (date de début) au plus ancien.
     *
     * @return tous les contrats
     */
    @Override
    public List<Contract> findAll() {
        return query(s -> s.createQuery(SELECT + " order by c.startDate desc", Contract.class)
                .getResultList());
    }

    /**
     * Plus grand numéro de contrat commençant par le préfixe, pour calculer le suivant.
     *
     * @param prefix début du numéro (ex. {@code "CTR-2026-"})
     * @return le numéro au plus grand compteur, ou {@link Optional#empty()} s'il n'y en a pas encore
     */
    public Optional<String> findMaxNumberWithPrefix(String prefix) {
        // Tri sur la valeur numérique du compteur, pas sur le texte : avec des largeurs différentes
        // (ex. "CTR-2026-0002" des données de démo et "CTR-2026-000003"), max() sur le texte se trompe
        // et renverrait toujours le même numéro suivant (doublon sur la colonne UNIQUE).
        return query(s -> s.createQuery(
                "select c.number from Contract c where c.number like :p"
                        + " order by cast(substring(c.number, :start) as Integer) desc", String.class)
                .setParameter("p", prefix + "%")
                .setParameter("start", prefix.length() + 1)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst());
    }

    /**
     * Passe en EXPIRE les contrats actifs ou suspendus dont la date de fin est antérieure à {@code today}.
     * Une seule requête UPDATE.
     *
     * @param today date du jour
     * @return le nombre de contrats passés en {@code EXPIRE}
     */
    public int expireEndedBefore(LocalDate today) {
        return query(s -> s.createMutationQuery("update Contract c set c.status = :expired"
                        + " where c.status in (:active, :suspended) and c.endDate < :today")
                .setParameter("expired", ContractStatus.EXPIRE)
                .setParameter("active", ContractStatus.ACTIF)
                .setParameter("suspended", ContractStatus.SUSPENDU)
                .setParameter("today", today)
                .executeUpdate());
    }

    /**
     * Contrat issu du renouvellement de celui-ci, s'il existe (colonne {@code contrat_precedent_id}).
     *
     * @param previousId identifiant du contrat renouvelé
     * @return le contrat de renouvellement, ou {@link Optional#empty()} s'il n'y en a pas
     */
    public Optional<Contract> findRenewalOf(Long previousId) {
        return query(s -> s.createQuery(SELECT + " where c.previousContract.id = :id", Contract.class)
                .setParameter("id", previousId)
                .setMaxResults(1)
                .uniqueResultOptional());
    }

    /**
     * Contrats d'un client, du plus récent (date de début) au plus ancien.
     *
     * @param clientId identifiant du client
     * @return les contrats du client
     */
    public List<Contract> findByClient(Long clientId) {
        return query(s -> s.createQuery(SELECT + " where cl.id = :clientId order by c.startDate desc", Contract.class)
                .setParameter("clientId", clientId)
                .getResultList());
    }

    /**
     * Contrats d'un client ayant l'un des statuts donnés, avec leurs garanties chargées
     * (page « Mes garanties », affichée après la fin de la transaction).
     *
     * @param clientId identifiant du client
     * @param statuses statuts acceptés
     * @return les contrats, du plus récent au plus ancien
     */
    public List<Contract> findByClientWithGuarantees(Long clientId, Collection<ContractStatus> statuses) {
        return query(s -> s.createQuery(SELECT + " left join fetch c.guarantees"
                        + " where cl.id = :clientId and c.status in (:statuses) order by c.startDate desc", Contract.class)
                .setParameter("clientId", clientId)
                .setParameterList("statuses", statuses)
                .getResultList());
    }

    /**
     * Recherche multi-critères : chaque critère null est ignoré.
     * Le mot-clé cherche dans le numéro de contrat et dans le nom, prénom et email du client
     * (partiel, sans tenir compte de la casse).
     *
     * @param criteria critères de recherche
     * @return les contrats trouvés, du plus récent au plus ancien
     */
    public List<Contract> search(ContractSearchRequest criteria) {
        StringBuilder hql = new StringBuilder(SELECT).append(" where 1 = 1");
        String keyword = criteria.keyword() == null ? "" : criteria.keyword().trim().toLowerCase();
        if (!keyword.isEmpty()) {
            hql.append(" and (lower(c.number) like :p or lower(cl.lastName) like :p"
                    + " or lower(cl.firstName) like :p or lower(cl.email) like :p"
                    + " or lower(concat(cl.firstName, ' ', cl.lastName)) like :p)");
        }
        if (criteria.status() != null) hql.append(" and c.status = :status");
        if (criteria.insuranceTypeId() != null) hql.append(" and t.id = :typeId");
        hql.append(" order by c.startDate desc");

        return query(s -> {
            var q = s.createQuery(hql.toString(), Contract.class);
            if (!keyword.isEmpty()) q.setParameter("p", "%" + keyword + "%");
            if (criteria.status() != null) q.setParameter("status", criteria.status());
            if (criteria.insuranceTypeId() != null) q.setParameter("typeId", criteria.insuranceTypeId());
            return q.getResultList();
        });
    }

    /**
     * Nombre de contrats par client, en une seule requête.
     *
     * @return id du client → nombre de contrats ; les clients sans contrat sont absents
     */
    public Map<Long, Long> countByClient() {
        return query(s -> s.createQuery(
                        "select c.client.id, count(c) from Contract c group by c.client.id", Object[].class)
                .getResultList()
                .stream()
                .collect(java.util.stream.Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1])));
    }

    /**
     * Nombre de garanties différentes souscrites par un client sur ses contrats ayant l'un des statuts donnés.
     *
     * @param clientId identifiant du client
     * @param statuses statuts des contrats pris en compte
     * @return le nombre de garanties distinctes
     */
    public long countDistinctGuaranteesOfClient(Long clientId, Collection<ContractStatus> statuses) {
        return query(s -> s.createQuery(
                        "select count(distinct g.id) from Contract c join c.guarantees g"
                                + " where c.client.id = :clientId and c.status in (:statuses)", Long.class)
                .setParameter("clientId", clientId)
                .setParameterList("statuses", statuses)
                .getSingleResult());
    }

    /**
     * Nombre de contrats par statut ; chaque statut est présent, à 0 au besoin.
     *
     * @return nombre de contrats pour chaque statut
     */
    public Map<ContractStatus, Long> countByStatus() {
        return countByEnum(ContractStatus.class, "status");
    }
}
