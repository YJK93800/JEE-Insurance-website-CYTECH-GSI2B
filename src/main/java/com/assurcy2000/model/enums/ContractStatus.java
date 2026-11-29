package com.assurcy2000.model.enums;

import java.util.List;

/**
 * Statut d'un contrat. Actions de l'agent ({@code ContractService}) :
 * <pre>
 *   EN_ATTENTE ─activer─▶ ACTIF ─suspendre─▶ SUSPENDU ─activer─▶ ACTIF
 *   EN_ATTENTE / ACTIF / SUSPENDU ─résilier─▶ RESILIE (définitif)
 *   ACTIF / EXPIRE ─renouveler─▶ nouveau contrat EN_ATTENTE lié à l'ancien
 * </pre>
 * Un contrat {@code ACTIF} ou {@code SUSPENDU} passe {@code EXPIRE} après sa date de fin.
 * Les règles sont ici pour être les mêmes dans {@code ContractService} et dans les JSP
 * ({@code ${contract.status.activatable}}…).
 */
public enum ContractStatus {
    /** Créé, pas encore activé. */
    EN_ATTENTE("En attente"),
    /** En vigueur. */
    ACTIF("Actif"),
    /** Suspendu temporairement, peut être réactivé. */
    SUSPENDU("Suspendu"),
    /** Arrivé à sa date de fin (définitif). */
    EXPIRE("Expiré"),
    /** Résilié (définitif). */
    RESILIE("Résilié");

    /** Contrats en cours ou sur le point de démarrer (voir {@link #isInForce()}), pour les requêtes « in (:statuses) ». */
    public static final List<ContractStatus> IN_FORCE = List.of(ACTIF, SUSPENDU, EN_ATTENTE);

    /** Libellé affiché à l'utilisateur ; {@code name()} reste la valeur envoyée dans les formulaires et stockée en base. */
    private final String label;

    /**
     * Associe le libellé affiché à la valeur.
     *
     * @param label libellé affiché
     */
    ContractStatus(String label) { this.label = label; }

    /**
     * @return le libellé affiché à l'utilisateur
     */
    public String getLabel() { return label; }

    /**
     * En cours ou sur le point de démarrer (EN_ATTENTE, ACTIF, SUSPENDU) : le contrat peut encore être
     * modifié ou résilié. {@code EXPIRE} et {@code RESILIE} sont définitifs.
     *
     * @return {@code true} si le contrat est en cours ou en attente
     */
    public boolean isInForce() {
        return IN_FORCE.contains(this);
    }

    /**
     * Peut être activé : en attente ou suspendu.
     *
     * @return {@code true} si l'action « activer » est possible
     */
    public boolean isActivatable() {
        return this == EN_ATTENTE || this == SUSPENDU;
    }

    /**
     * Peut être suspendu : actif seulement.
     *
     * @return {@code true} si l'action « suspendre » est possible
     */
    public boolean isSuspendable() {
        return this == ACTIF;
    }

    /**
     * Peut être renouvelé : actif ou expiré (un contrat ne se renouvelle qu'une fois, vérifié par le service).
     *
     * @return {@code true} si l'action « renouveler » est possible
     */
    public boolean isRenewable() {
        return this == ACTIF || this == EXPIRE;
    }
}
