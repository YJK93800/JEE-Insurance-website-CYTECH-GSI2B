package com.assurcy2000.model.enums;

import java.util.List;

public enum PaymentStatus {
    EN_ATTENTE("En attente"),
    EFFECTUE("Effectué"),
    EN_RETARD("En retard"),
    ANNULE("Annulé");

    /** Échéances encore à payer, pour les requêtes « in (:statuses) » (voir isUnpaid). */
    public static final List<PaymentStatus> UNPAID = List.of(EN_ATTENTE, EN_RETARD);

    /** Libellé affiché ; name() reste la valeur des formulaires et de la base. */
    private final String label;

    PaymentStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Échéance encore à payer : EN_ATTENTE ou EN_RETARD. */
    public boolean isUnpaid() {
        return this == EN_ATTENTE || this == EN_RETARD;
    }
}
