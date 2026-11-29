package com.assurcy2000.security;

import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.Role;
import com.assurcy2000.service.exceptions.ForbiddenException;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.assurcy2000.security.Permission.*;

/**
 * Droits de chaque rôle, et vérifications utilisées par les services.
 * <p>
 * {@link #BY_ROLE} est la seule définition de « quel rôle a quel droit ». Les services appellent
 * {@link #require} (403 si le droit manque), {@link #readsAll} pour une liste et {@link #canRead}
 * pour un élément précis.
 */
public final class Policy {

    /**
     * Droits de chaque rôle (nom du rôle → droits).
     */
    private static final Map<String, Set<Permission>> BY_ROLE = Map.of(
            Role.CLIENT, EnumSet.of(
                    CONTRACT_READ_OWN, CLAIM_READ_OWN, CLAIM_CREATE_OWN, PAYMENT_READ_OWN, AI_ASSISTANT),
            Role.AGENT, EnumSet.of(
                    CLIENT_READ, CLIENT_UPDATE, CONTRACT_READ_ALL, CONTRACT_WRITE, CLAIM_READ_ALL, CLAIM_UPDATE,
                    PAYMENT_READ_ALL, PAYMENT_WRITE, GUARANTEE_MANAGE, STATS_READ),
            Role.ADMIN, EnumSet.of(
                    CLIENT_READ, CONTRACT_READ_ALL, CLAIM_READ_ALL, PAYMENT_READ_ALL,
                    INSURANCE_TYPE_MANAGE, STATS_READ, USER_MANAGE));

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Policy() { }

    /**
     * @param user       utilisateur connecté (peut être {@code null})
     * @param permission droit demandé
     * @return {@code true} si l'utilisateur est connecté et que son rôle a ce droit
     */
    public static boolean can(SessionUser user, Permission permission) {
        return user != null && BY_ROLE.getOrDefault(user.role(), Set.of()).contains(permission);
    }

    /**
     * Vérifie que l'utilisateur a un droit.
     *
     * @param user       utilisateur connecté (peut être {@code null})
     * @param permission droit demandé
     * @throws ForbiddenException si l'utilisateur n'est pas connecté ou n'a pas ce droit
     */
    public static void require(SessionUser user, Permission permission) {
        if (!can(user, permission)) throw new ForbiddenException();
    }

    /**
     * Pour ce qui est ouvert à tout utilisateur connecté, quel que soit son rôle
     * (son profil, le catalogue…). Renvoie l'utilisateur pour pouvoir l'utiliser directement.
     *
     * @param user utilisateur connecté (peut être {@code null})
     * @return le même utilisateur
     * @throws ForbiddenException si personne n'est connecté
     */
    public static SessionUser requireLoggedIn(SessionUser user) {
        if (user == null) throw new ForbiddenException();
        return user;
    }

    /*
     * Règle de lecture commune aux contrats, sinistres et paiements :
     *   permission "ALL" (agent, admin)  -> tout
     *   permission "OWN" (client)        -> seulement ce qui lui appartient
     *   aucune des deux                  -> interdit
     */

    /**
     * Pour une liste : true = l'utilisateur voit tout, false = seulement les siens.
     * Lève ForbiddenException s'il n'a ni l'une ni l'autre permission.
     *
     * @param user utilisateur connecté
     * @param all  droit de lire tout (ex. {@code CONTRACT_READ_ALL})
     * @param own  droit de lire les siens (ex. {@code CONTRACT_READ_OWN})
     * @return {@code true} s'il voit tout, {@code false} s'il ne voit que les siens
     * @throws ForbiddenException s'il n'a aucun des deux droits
     */
    public static boolean readsAll(SessionUser user, Permission all, Permission own) {
        if (can(user, all)) return true;
        require(user, own);
        return false;
    }

    /**
     * Pour un élément précis : l'utilisateur peut-il le lire ?
     * ownerId = id du client propriétaire (ex. contract.getClient().getId()).
     * Les services renvoient « introuvable » quand c'est false, pour ne pas révéler qu'un id existe.
     *
     * @param user    utilisateur connecté
     * @param all     droit de lire tout
     * @param own     droit de lire les siens
     * @param ownerId id du client propriétaire de l'élément
     * @return {@code true} si l'utilisateur peut lire l'élément
     */
    public static boolean canRead(SessionUser user, Permission all, Permission own, Long ownerId) {
        if (can(user, all)) return true;
        return can(user, own) && ownerId != null && ownerId.equals(user.id());
    }
}
