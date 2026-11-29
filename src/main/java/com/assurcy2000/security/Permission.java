package com.assurcy2000.security;

/**
 * Droits de l'application, vérifiés par les services avec {@link Policy}.
 * <p>
 * Les droits {@code _OWN} limitent l'accès aux données du client connecté ; les droits {@code _ALL}
 * donnent accès aux données de tous les clients. La répartition par rôle est dans {@link Policy}.
 */
public enum Permission {
    /** Lire ses propres contrats (client). */
    CONTRACT_READ_OWN,
    /** Lire les contrats de tous les clients. */
    CONTRACT_READ_ALL,
    /** Créer, modifier, activer, suspendre, résilier et renouveler des contrats. */
    CONTRACT_WRITE,
    /** Lire ses propres sinistres (client). */
    CLAIM_READ_OWN,
    /** Lire les sinistres de tous les clients, et leurs commentaires internes. */
    CLAIM_READ_ALL,
    /** Déclarer un sinistre sur ses contrats et y joindre des pièces (client). */
    CLAIM_CREATE_OWN,
    /** Traiter un sinistre : statut, indemnisation, commentaires. */
    CLAIM_UPDATE,
    /** Lire ses propres paiements (client). */
    PAYMENT_READ_OWN,
    /** Lire les paiements de tous les clients. */
    PAYMENT_READ_ALL,
    /** Enregistrer le paiement d'une échéance. */
    PAYMENT_WRITE,
    /** Consulter les clients et leur fiche. */
    CLIENT_READ,
    /** Corriger le nom d'un client. */
    CLIENT_UPDATE,
    /** Gérer le catalogue des garanties. */
    GUARANTEE_MANAGE,
    /** Gérer les types d'assurance. */
    INSURANCE_TYPE_MANAGE,
    /** Consulter les statistiques. */
    STATS_READ,
    /** Gérer les comptes : activation, rôle, nom de n'importe quel utilisateur. */
    USER_MANAGE,
    /** Utiliser l'assistant IA. */
    AI_ASSISTANT
}
