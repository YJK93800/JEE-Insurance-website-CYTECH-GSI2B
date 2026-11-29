package com.assurcy2000.dao;

import com.assurcy2000.persistence.HibernateUtil;
import org.hibernate.Session;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * CRUD commun à tous les DAO Hibernate.
 * <p>
 * Aucun DAO n'ouvre de transaction : ils travaillent sur la session courante,
 * ouverte par le service via {@code TransactionRunner}. Appeler un DAO hors transaction
 * lève une erreur Hibernate.
 *
 * @param <T>  type de l'entité gérée
 * @param <ID> type de sa clé primaire
 */
public abstract class BaseDao<T, ID extends Serializable> {

    /** Classe de l'entité, utilisée pour les requêtes génériques. */
    private final Class<T> entityClass;

    /**
     * @param entityClass classe de l'entité gérée par le DAO
     */
    protected BaseDao(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    /**
     * Enregistre une nouvelle entité ({@code persist}).
     *
     * @param entity entité à enregistrer
     * @return la même entité, désormais gérée par la session (son id est rempli)
     */
    public T save(T entity) {
        session().persist(entity);
        return entity;
    }

    /**
     * Enregistre les modifications d'une entité ({@code merge}).
     *
     * @param entity entité modifiée
     * @return l'entité gérée par la session, qui contient les modifications
     */
    public T update(T entity) {
        return session().merge(entity);
    }

    /**
     * Supprime une entité.
     * <p>
     * Si l'entité n'est pas rattachée à la session courante, elle y est d'abord rattachée
     * ({@code merge}), sinon Hibernate refuserait la suppression.
     *
     * @param entity entité à supprimer
     */
    public void delete(T entity) {
        Session s = session();
        s.remove(s.contains(entity) ? entity : s.merge(entity));
    }

    /**
     * Cherche une entité par sa clé primaire.
     *
     * @param id clé primaire
     * @return l'entité, ou {@link Optional#empty()} si elle n'existe pas
     */
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(session().find(entityClass, id));
    }

    /**
     * Référence vers une entité dont on connaît l'id, sans la charger : aucune requête SQL.
     * Sert à remplir une clé étrangère (ex. contract.setAgent(...)) quand on sait que la ligne existe,
     * comme l'utilisateur connecté. Seul {@code getId()} est utilisable sans transaction ; lire un autre champ
     * déclenche le chargement, donc uniquement dans la transaction en cours.
     *
     * @param id clé primaire de l'entité
     * @return une référence (proxy) vers l'entité
     */
    public T getReference(ID id) {
        return session().getReference(entityClass, id);
    }

    /**
     * Renvoie toutes les entités de ce type, sans ordre particulier.
     * <p>
     * Les sous-classes redéfinissent souvent cette méthode pour charger les relations
     * affichées et trier le résultat.
     *
     * @return toutes les entités
     */
    public List<T> findAll() {
        return session().createQuery("from " + entityClass.getSimpleName(), entityClass).getResultList();
    }

    /**
     * Nombre d'entités pour chaque valeur d'un champ enum (ex. combien de contrats ACTIF, EXPIRE…).
     * Toutes les valeurs de l'enum sont présentes dans le résultat, à 0 si aucune entité ne l'a.
     * <p>
     * {@code field} est concaténé dans la requête HQL : n'appeler cette méthode qu'avec une
     * constante écrite dans le code, jamais avec une saisie utilisateur.
     *
     * @param enumType classe de l'enum
     * @param field    nom du champ Java (ex. {@code "status"})
     * @param <E>      type de l'enum
     * @return nombre d'entités pour chaque valeur de l'enum
     */
    protected <E extends Enum<E>> Map<E, Long> countByEnum(Class<E> enumType, String field) {
        return query(s -> {
            Map<E, Long> result = new EnumMap<>(enumType);
            for (E value : enumType.getEnumConstants()) {
                result.put(value, 0L);
            }
            s.createQuery("select e." + field + ", count(e) from " + entityClass.getSimpleName()
                            + " e group by e." + field, Object[].class)
                    .getResultList()
                    .forEach(row -> result.put(enumType.cast(row[0]), (Long) row[1]));
            return result;
        });
    }

    /**
     * Session de la transaction en cours (celle ouverte par le service).
     *
     * @return la session Hibernate courante
     */
    protected Session session() {
        return HibernateUtil.getSessionFactory().getCurrentSession();
    }

    /**
     * Raccourci pour les requêtes des sous-classes : exécute {@code work} avec la session courante.
     *
     * @param work requête à exécuter
     * @param <R>  type du résultat
     * @return le résultat de la requête
     */
    protected <R> R query(Function<Session, R> work) {
        return work.apply(session());
    }
}
