package com.assurcy2000.dao;

import com.assurcy2000.model.Guarantee;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Accès au catalogue des garanties ({@link Guarantee}).
 */
public class GuaranteeDao extends BaseDao<Guarantee, Long> {

    /**
     * Crée le DAO des entités {@link Guarantee}.
     */
    public GuaranteeDao() { super(Guarantee.class); }

    /**
     * Cherche une garantie par son nom exact (pour vérifier qu'il est unique).
     *
     * @param name nom de la garantie
     * @return la garantie, ou {@link Optional#empty()} si aucune n'a ce nom
     */
    public Optional<Guarantee> findByName(String name) {
        return query(s -> s.createQuery("from Guarantee g where g.name = :name", Guarantee.class)
                .setParameter("name", name)
                .uniqueResultOptional());
    }

    /**
     * Tout le catalogue, garanties actives et désactivées, trié par nom (page de gestion de l'agent).
     *
     * @return toutes les garanties
     */
    public List<Guarantee> findAllOrderByName() {
        return query(s -> s.createQuery("from Guarantee g order by g.name", Guarantee.class)
                .getResultList());
    }

    /**
     * Garanties actives, triées par nom (proposées dans les formulaires).
     *
     * @return les garanties actives
     */
    public List<Guarantee> findAllActive() {
        return query(s -> s.createQuery(
                "from Guarantee g where g.active = true order by g.name", Guarantee.class)
                .getResultList());
    }

    /**
     * Garanties proposées par un type d'assurance, triées par nom.
     *
     * @param insuranceTypeId identifiant du type d'assurance
     * @return les garanties du type
     */
    public List<Guarantee> findByInsuranceType(Long insuranceTypeId) {
        return query(s -> s.createQuery(
                "select g from InsuranceType t join t.guarantees g where t.id = :id order by g.name",
                Guarantee.class)
                .setParameter("id", insuranceTypeId)
                .getResultList());
    }

    /**
     * Indique si au moins un contrat utilise la garantie (elle ne peut alors pas être supprimée).
     *
     * @param guaranteeId identifiant de la garantie
     * @return {@code true} si la garantie est utilisée
     */
    public boolean isUsedInContract(Long guaranteeId) {
        return query(s -> s.createQuery(
                "select count(c) from Contract c join c.guarantees g where g.id = :id", Long.class)
                .setParameter("id", guaranteeId)
                .getSingleResult() > 0);
    }

    /**
     * Nombre de contrats par garantie, en une seule requête.
     *
     * @return id de la garantie → nombre de contrats ; une garantie absente vaut 0
     */
    public Map<Long, Long> countContractsByGuarantee() {
        return query(s -> {
            Map<Long, Long> result = new HashMap<>();
            s.createQuery("select g.id, count(c) from Contract c join c.guarantees g group by g.id", Object[].class)
                    .getResultList()
                    .forEach(row -> result.put((Long) row[0], (Long) row[1]));
            return result;
        });
    }
}
