package com.assurcy2000.persistence;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.function.Supplier;

/**
 * Implémentation Hibernate : ouvre une transaction sur la session du thread courant
 * ({@code hibernate.current_session_context_class = thread}). Les DAO récupèrent cette même
 * session via {@code getCurrentSession()}, donc tous partagent la transaction.
 * <p>
 * Au commit ou au rollback, Hibernate ferme la session automatiquement.
 */
public class HibernateTransactionRunner implements TransactionRunner {

    /**
     * Exécute {@code work} dans une transaction : commit si tout se passe bien, rollback si une
     * exception est levée.
     * <p>
     * Si une transaction est déjà ouverte (un service qui appelle un autre service), {@code work}
     * s'exécute dedans, sans en ouvrir une nouvelle : le commit est fait par la transaction extérieure.
     *
     * @param work code à exécuter
     * @param <R>  type du résultat
     * @return le résultat de {@code work}
     * @throws RuntimeException l'exception levée par {@code work}, après le rollback
     */
    @Override
    public <R> R inTransaction(Supplier<R> work) {
        Session session = HibernateUtil.getSessionFactory().getCurrentSession();

        // Déjà dans une transaction (un service qui appelle un autre service) : on la réutilise.
        if (session.getTransaction().isActive()) {
            return work.get();
        }

        Transaction tx = session.beginTransaction();
        try {
            R result = work.get();
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                try { tx.rollback(); } catch (RuntimeException ignored) { /* on garde l'exception d'origine */ }
            }
            throw e;
        }
    }
}
