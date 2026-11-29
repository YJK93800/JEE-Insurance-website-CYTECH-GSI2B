package com.assurcy2000.dao;

import com.assurcy2000.model.InsuranceType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Accès aux types d'assurance ({@link InsuranceType}), toujours chargés avec leurs garanties.
 */
public class InsuranceTypeDao extends BaseDao<InsuranceType, Long> {

    /**
     * Crée le DAO des entités {@link InsuranceType}.
     */
    public InsuranceTypeDao() { super(InsuranceType.class); }

    /**
     * Cherche un type d'assurance avec ses garanties.
     *
     * @param id identifiant du type
     * @return le type, ou {@link Optional#empty()} s'il n'existe pas
     */
    @Override
    public Optional<InsuranceType> findById(Long id) {
        return query(s -> s.createQuery(
                "select t from InsuranceType t left join fetch t.guarantees where t.id = :id",
                InsuranceType.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    /**
     * Tous les types d'assurance (actifs et désactivés) avec leurs garanties, triés par nom.
     *
     * @return tous les types
     */
    @Override
    public List<InsuranceType> findAll() {
        return query(s -> s.createQuery(
                "select t from InsuranceType t left join fetch t.guarantees order by t.name",
                InsuranceType.class)
                .getResultList());
    }

    /**
     * Types d'assurance actifs avec leurs garanties, triés par nom (proposés pour un nouveau contrat).
     *
     * @return les types actifs
     */
    public List<InsuranceType> findAllActive() {
        return query(s -> s.createQuery(
                "select t from InsuranceType t left join fetch t.guarantees where t.active = true order by t.name",
                InsuranceType.class)
                .getResultList());
    }

    /**
     * Cherche un type d'assurance par son nom exact (pour vérifier qu'il est unique).
     *
     * @param name nom du type
     * @return le type, ou {@link Optional#empty()} si aucun n'a ce nom
     */
    public Optional<InsuranceType> findByName(String name) {
        return query(s -> s.createQuery("from InsuranceType t where t.name = :name", InsuranceType.class)
                .setParameter("name", name)
                .uniqueResultOptional());
    }

    /**
     * Nombre de contrats par type d'assurance, en une seule requête.
     *
     * @return id du type → nombre de contrats ; un type absent vaut 0
     */
    public Map<Long, Long> countContractsByType() {
        return query(s -> {
            Map<Long, Long> result = new HashMap<>();
            s.createQuery("select c.insuranceType.id, count(c) from Contract c group by c.insuranceType.id", Object[].class)
                    .getResultList()
                    .forEach(row -> result.put((Long) row[0], (Long) row[1]));
            return result;
        });
    }

    /**
     * Indique si au moins un contrat utilise ce type (il ne peut alors pas être supprimé).
     *
     * @param insuranceTypeId identifiant du type
     * @return {@code true} si le type est utilisé
     */
    public boolean isUsedByContract(Long insuranceTypeId) {
        return query(s -> s.createQuery(
                "select count(c) from Contract c where c.insuranceType.id = :id", Long.class)
                .setParameter("id", insuranceTypeId)
                .getSingleResult() > 0);
    }
}
