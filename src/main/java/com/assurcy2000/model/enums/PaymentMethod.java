package com.assurcy2000.model.enums;

/** Mode de paiement d'une échéance, choisi par l'agent quand il enregistre le paiement. */
public enum PaymentMethod {
    /** Carte bancaire. */
    CARTE("Carte bancaire"),
    /** Virement. */
    VIREMENT("Virement"),
    /** Prélèvement. */
    PRELEVEMENT("Prélèvement"),
    /** Chèque. */
    CHEQUE("Chèque"),
    /** Espèces. */
    ESPECES("Espèces");

    /** Libellé affiché ; {@code name()} reste la valeur des formulaires et de la base. */
    private final String label;

    /**
     * Associe le libellé affiché à la valeur.
     *
     * @param label libellé affiché
     */
    PaymentMethod(String label) { this.label = label; }

    /**
     * @return le libellé affiché à l'utilisateur
     */
    public String getLabel() { return label; }
}
