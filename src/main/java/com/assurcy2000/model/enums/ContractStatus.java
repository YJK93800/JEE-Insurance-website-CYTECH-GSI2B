package com.assurcy2000.model.enums;

import java.util.List;

/**
 * Statut d'un contrat. Actions de l'agent (ContractService) :
 *   EN_ATTENTE ─activer─▶ ACTIF ─suspendre─▶ SUSPENDU ─activer─▶ ACTIF
 *   EN_ATTENTE / ACTIF / SUSPENDU ─résilier─▶ RESILIE (définitif)
 *   ACTIF / EXPIRE ─renouveler─▶ nouveau contrat EN_ATTENTE lié à l'ancien
 * Les règles sont ici pour être les mêmes dans ContractService et dans les JSP
 * (${contract.status.activatable}…).
 */
public enum ContractStatus {
    EN_ATTENTE("En attente"),
    ACTIF("Actif"),
    SUSPENDU("Suspendu"),
    EXPIRE("Expiré"),
    RESILIE("Résilié");

    /** Contrats en cours ou sur le point de démarrer (voir isInForce), pour les requêtes « in (:statuses) ». */
    public static final List<ContractStatus> IN_FORCE = List.of(ACTIF, SUSPENDU, EN_ATTENTE);

    /** Libellé affiché à l'utilisateur ; name() reste la valeur envoyée dans les formulaires et stockée en base. */
    private final String label;

    ContractStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /**
     * En cours ou sur le point de démarrer (EN_ATTENTE, ACTIF, SUSPENDU) : le contrat peut encore être
     * modifié ou résilié. EXPIRE et RESILIE sont définitifs.
     */
    public boolean isInForce() {
        return IN_FORCE.contains(this);
    }

    /** Peut être activé : en attente ou suspendu. */
    public boolean isActivatable() {
        return this == EN_ATTENTE || this == SUSPENDU;
    }

    /** Peut être suspendu : actif seulement. */
    public boolean isSuspendable() {
        return this == ACTIF;
    }

    /** Peut être renouvelé : actif ou expiré (un contrat ne se renouvelle qu'une fois, vérifié par le service). */
    public boolean isRenewable() {
        return this == ACTIF || this == EXPIRE;
    }
}
