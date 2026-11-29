package com.assurcy2000.model.enums;

import java.util.List;

/**
 * Statut d'une échéance de paiement.
 * <p>
 * Une échéance est créée {@code EN_ATTENTE}, puis devient {@code EFFECTUE} une fois payée,
 * ou {@code EN_RETARD} si sa date est dépassée sur un contrat en cours.
 */
public enum PaymentStatus {
    /** À payer, date pas encore dépassée. */
    EN_ATTENTE("En attente"),
    /** Payée. */
    EFFECTUE("Effectué"),
    /** À payer, date dépassée. */
    EN_RETARD("En retard"),
    /** Annulée (plus à payer). */
    ANNULE("Annulé");

    /** Échéances encore à payer, pour les requêtes « in (:statuses) » (voir {@link #isUnpaid()}). */
    public static final List<PaymentStatus> UNPAID = List.of(EN_ATTENTE, EN_RETARD);

    /** Libellé affiché ; {@code name()} reste la valeur des formulaires et de la base. */
    private final String label;

    /**
     * Associe le libellé affiché à la valeur.
     *
     * @param label libellé affiché
     */
    PaymentStatus(String label) { this.label = label; }

    /**
     * @return le libellé affiché à l'utilisateur
     */
    public String getLabel() { return label; }

    /**
     * Échéance encore à payer : {@code EN_ATTENTE} ou {@code EN_RETARD}.
     *
     * @return {@code true} si l'échéance n'est pas encore payée
     */
    public boolean isUnpaid() {
        return this == EN_ATTENTE || this == EN_RETARD;
    }
}
