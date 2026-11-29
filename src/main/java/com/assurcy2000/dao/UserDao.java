package com.assurcy2000.dao;

import com.assurcy2000.model.Role;
import com.assurcy2000.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux utilisateurs ({@link User}), toujours chargés avec leur rôle.
 * <p>
 * Les emails sont comparés en minuscules et sans espaces autour.
 */
public class UserDao extends BaseDao<User, Long> {

    /**
     * Crée le DAO des entités {@link User}.
     */
    public UserDao() { super(User.class); }

    /**
     * Cherche un utilisateur avec son rôle.
     *
     * @param id identifiant de l'utilisateur
     * @return l'utilisateur, ou {@link Optional#empty()} s'il n'existe pas
     */
    @Override
    public Optional<User> findById(Long id) {
        return query(s -> s.createQuery(
                        "select u from User u join fetch u.role where u.id = :id", User.class)
                .setParameter("id", id)
                .uniqueResultOptional());
    }

    /**
     * Tous les utilisateurs avec leur rôle, triés par nom puis prénom.
     *
     * @return tous les utilisateurs
     */
    @Override
    public List<User> findAll() {
        return query(s -> s.createQuery(
                        "select u from User u join fetch u.role order by u.lastName, u.firstName", User.class)
                .getResultList());
    }

    /**
     * Cherche un utilisateur par son email (connexion).
     *
     * @param email email saisi (mis en minuscules et sans espaces autour)
     * @return l'utilisateur, ou {@link Optional#empty()} si aucun compte n'a cet email
     */
    public Optional<User> findByEmail(String email) {
        return query(s -> s.createQuery(
                        "select u from User u join fetch u.role where u.email = :email", User.class)
                .setParameter("email", email.trim().toLowerCase())
                .uniqueResultOptional());
    }

    /**
     * Indique si un compte utilise déjà cet email.
     *
     * @param email email à tester (mis en minuscules et sans espaces autour)
     * @return {@code true} si l'email est déjà utilisé
     */
    public boolean existsByEmail(String email) {
        return query(s -> s.createQuery(
                        "select count(u) from User u where u.email = :email", Long.class)
                .setParameter("email", email.trim().toLowerCase())
                .getSingleResult() > 0);
    }

    /**
     * Utilisateurs ayant un rôle donné, triés par nom.
     *
     * @param roleName nom du rôle
     * @return les utilisateurs de ce rôle
     */
    public List<User> findByRole(String roleName) {
        return query(s -> s.createQuery(
                        "select u from User u join fetch u.role r where r.name = :role order by u.lastName",
                        User.class)
                .setParameter("role", roleName)
                .getResultList());
    }

    /**
     * Nombre d'utilisateurs ayant ce rôle, sans les charger.
     *
     * @param roleName nom du rôle
     * @return le nombre d'utilisateurs
     */
    public long countByRole(String roleName) {
        return query(s -> s.createQuery(
                        "select count(u) from User u where u.role.name = :role", Long.class)
                .setParameter("role", roleName)
                .getSingleResult());
    }

    /**
     * Clients dont le prénom, le nom, « prénom nom », l'email ou le téléphone contient le mot-clé
     * (sans tenir compte de la casse). Mot-clé vide : tous les clients.
     *
     * @param keyword mot-clé recherché ({@code null} ou vide : tous les clients)
     * @return les clients trouvés, triés par nom puis prénom
     */
    public List<User> searchClients(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        StringBuilder hql = new StringBuilder("select u from User u join fetch u.role r where r.name = :role");
        if (!k.isEmpty()) {
            hql.append(" and (lower(u.firstName) like :p or lower(u.lastName) like :p or lower(u.email) like :p"
                    + " or lower(concat(u.firstName, ' ', u.lastName)) like :p or u.phone like :p)");
        }
        hql.append(" order by u.lastName, u.firstName");
        return query(s -> {
            var q = s.createQuery(hql.toString(), User.class).setParameter("role", Role.CLIENT);
            if (!k.isEmpty()) q.setParameter("p", "%" + k + "%");
            return q.getResultList();
        });
    }
}