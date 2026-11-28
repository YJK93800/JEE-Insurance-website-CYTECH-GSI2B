package com.assurcy2000.model.enums;

/**
 * Statut d'un sinistre. Cycle de vie :
 *   DECLARE -> EN_ANALYSE -> ACCEPTE -> INDEMNISE
 *                         -> REFUSE
 * Les règles sont ici pour être les mêmes dans ClaimService et dans les JSP
 * (${claim.status.underReview}).
 */
public enum ClaimStatus {
    DECLARE("Déclaré"),
    EN_ANALYSE("En analyse"),
    ACCEPTE("Accepté"),
    REFUSE("Refusé"),
    INDEMNISE("Indemnisé");

    /** Libellé affiché ; name() reste la valeur des formulaires et de la base. */
    private final String label;

    ClaimStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /**
     * Changement de statut autorisé par l'agent (bouton « Nouveau statut »).
     * ACCEPTE -> INDEMNISE ne passe pas par ici : c'est l'indemnisation (ClaimService.indemnify).
     */
    public boolean canMoveTo(ClaimStatus next) {
        return switch (this) {
            case DECLARE -> next == EN_ANALYSE;
            case EN_ANALYSE -> next == ACCEPTE || next == REFUSE;
            case ACCEPTE, REFUSE, INDEMNISE -> false;
        };
    }

    /** Dossier pas encore tranché (DECLARE ou EN_ANALYSE) : le client peut encore ajouter des pièces. */
    public boolean isUnderReview() {
        return this == DECLARE || this == EN_ANALYSE;
    }

    /** Dossier en cours, pas encore clos : ni refusé, ni indemnisé (tableau de bord du client). */
    public boolean isOpen() {
        return this != REFUSE && this != INDEMNISE;
    }
}
