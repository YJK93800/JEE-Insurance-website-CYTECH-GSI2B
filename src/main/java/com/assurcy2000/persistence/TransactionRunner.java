package com.assurcy2000.persistence;

import java.util.function.Supplier;

/**
 * Délimite une transaction autour d'un cas d'usage complet.
 * Ce sont les services qui l'utilisent : tout ce qui est fait dans {@code work}
 * (plusieurs appels de DAO) est validé ensemble, ou annulé ensemble.
 * <p>
 * Interface pour pouvoir passer un runner « direct » dans les tests, sans base de données.
 */
public interface TransactionRunner {

    /**
     * Exécute {@code work} dans une transaction et renvoie son résultat.
     *
     * @param work code à exécuter
     * @param <R>  type du résultat
     * @return le résultat de {@code work}
     */
    <R> R inTransaction(Supplier<R> work);

    /**
     * Variante de {@link #inTransaction} pour du code qui ne renvoie rien.
     *
     * @param work code à exécuter
     */
    default void run(Runnable work) {
        inTransaction(() -> { work.run(); return null; });
    }
}
