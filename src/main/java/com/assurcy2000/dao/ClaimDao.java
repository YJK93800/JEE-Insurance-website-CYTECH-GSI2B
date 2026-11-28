package com.assurcy2000.dao;

import com.assurcy2000.model.Claim;
import com.assurcy2000.model.enums.ClaimStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ClaimDao extends BaseDao<Claim, Long> {

    private static final String SELECT =
            "select s from Claim s join fetch s.contract c join fetch c.client cl left join fetch s.agent a";

    public ClaimDao() { super(Claim.class); }

    @Override
    public Optional<Claim> findById(Long id) {
        return query(s -> s.createQuery(SELECT + " where s.id = :id", Claim.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    @Override
    public List<Claim> findAll() {
        return query(s -> s.createQuery(SELECT + " order by s.declaredAt desc", Claim.class)
                .getResultList());
    }

    /** Plus grand numéro commençant par le préfixe (ex. "SIN-2026-"), vide s'il n'y en a pas encore. */
    public Optional<String> findMaxNumberWithPrefix(String prefix) {
        return query(s -> Optional.ofNullable(s.createQuery(
                "select max(c.number) from Claim c where c.number like :p", String.class)
                .setParameter("p", prefix + "%")
                .getSingleResult()));
    }

    /** Nombre de sinistres d'un client, sans les charger. */
    public long countByClient(Long clientId) {
        return query(s -> s.createQuery(
                "select count(s) from Claim s where s.contract.client.id = :clientId", Long.class)
                .setParameter("clientId", clientId)
                .getSingleResult());
    }

    public List<Claim> findByClient(Long clientId) {
        return query(s -> s.createQuery(SELECT + " where cl.id = :clientId order by s.declaredAt desc", Claim.class)
                .setParameter("clientId", clientId)
                .getResultList());
    }

    public Map<ClaimStatus, Long> countByStatus() {
        return countByEnum(ClaimStatus.class, "status");
    }
}
