package com.assurcy2000.dao;

import com.assurcy2000.model.Payment;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.model.enums.PaymentStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Accès aux paiements et échéances ({@link Payment}).
 */
public class PaymentDao extends BaseDao<Payment, Long> {

    /** Le contrat et son client sont chargés : les pages affichent le numéro de contrat et le nom du client. */
    private static final String SELECT = "select p from Payment p join fetch p.contract c join fetch c.client cl";

    /**
     * Crée le DAO des entités {@link Payment}.
     */
    public PaymentDao() { super(Payment.class); }

    /**
     * Cherche un paiement avec son contrat et le client du contrat.
     *
     * @param id identifiant du paiement
     * @return le paiement, ou {@link Optional#empty()} s'il n'existe pas
     */
    @Override
    public Optional<Payment> findById(Long id) {
        return query(s -> s.createQuery(SELECT + " where p.id = :id", Payment.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    /**
     * Tous les paiements, de l'échéance la plus récente à la plus ancienne.
     *
     * @return tous les paiements
     */
    @Override
    public List<Payment> findAll() {
        return query(s -> s.createQuery(SELECT + " order by p.dueDate desc, p.id desc", Payment.class)
                .getResultList());
    }

    /**
     * Échéances d'un contrat, de la plus ancienne à la plus récente.
     *
     * @param contractId identifiant du contrat
     * @return les paiements du contrat
     */
    public List<Payment> findByContract(Long contractId) {
        return query(s -> s.createQuery(SELECT + " where c.id = :contractId order by p.dueDate", Payment.class)
                .setParameter("contractId", contractId)
                .getResultList());
    }

    /**
     * Nombre d'échéances d'un client, sans les charger.
     *
     * @param clientId identifiant du client
     * @return le nombre d'échéances
     */
    public long countByClient(Long clientId) {
        return query(s -> s.createQuery(
                "select count(p) from Payment p where p.contract.client.id = :clientId", Long.class)
                .setParameter("clientId", clientId)
                .getSingleResult());
    }

    /**
     * Paiements d'un client, de l'échéance la plus récente à la plus ancienne.
     *
     * @param clientId identifiant du client
     * @return les paiements du client
     */
    public List<Payment> findByClient(Long clientId) {
        return query(s -> s.createQuery(SELECT + " where cl.id = :clientId order by p.dueDate desc, p.id desc", Payment.class)
                .setParameter("clientId", clientId)
                .getResultList());
    }

    /**
     * Échéances non payées (en attente ou en retard) dont la date est au plus tard {@code until},
     * les plus anciennes d'abord.
     *
     * @param until date limite (incluse)
     * @return les échéances à payer
     */
    public List<Payment> findUnpaidDueUntil(LocalDate until) {
        return query(s -> s.createQuery(
                SELECT + " where p.status in :unpaid and p.dueDate <= :until order by p.dueDate, c.number", Payment.class)
                .setParameter("unpaid", PaymentStatus.UNPAID)
                .setParameter("until", until)
                .getResultList());
    }

    /**
     * Passe EN_RETARD les échéances EN_ATTENTE dont la date est dépassée, sur les contrats en cours
     * (ACTIF ou SUSPENDU : un contrat pas encore activé n'est pas en retard de paiement).
     * Requête UPDATE en masse : pas de jointure implicite possible, d'où la sous-requête sur les contrats.
     *
     * @param today date du jour
     * @return nombre d'échéances passées en retard
     */
    public int markOverdue(LocalDate today) {
        return query(s -> s.createMutationQuery(
                "update Payment p set p.status = :late"
                        + " where p.status = :pending and p.dueDate < :today"
                        + " and p.contract.id in (select c.id from Contract c where c.status in :running)")
                .setParameter("late", PaymentStatus.EN_RETARD)
                .setParameter("pending", PaymentStatus.EN_ATTENTE)
                .setParameter("today", today)
                .setParameter("running", List.of(ContractStatus.ACTIF, ContractStatus.SUSPENDU))
                .executeUpdate());
    }
}
