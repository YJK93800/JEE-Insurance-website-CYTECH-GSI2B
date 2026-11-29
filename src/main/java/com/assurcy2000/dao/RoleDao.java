package com.assurcy2000.dao;

import com.assurcy2000.model.Role;

import java.util.Optional;

/**
 * Accès aux rôles ({@link Role}).
 */
public class RoleDao extends BaseDao<Role, Long> {

    /**
     * Crée le DAO des entités {@link Role}.
     */
    public RoleDao() { super(Role.class); }

    /**
     * Cherche un rôle par son nom.
     *
     * @param name nom du rôle ({@link Role#CLIENT}, {@link Role#AGENT} ou {@link Role#ADMIN})
     * @return le rôle, ou {@link Optional#empty()} s'il n'existe pas
     */
    public Optional<Role> findByName(String name) {
        return query(s -> s.createQuery("from Role r where r.name = :name", Role.class)
                .setParameter("name", name)
                .uniqueResultOptional());
    }
}