package com.assurcy2000.model.enums;

/**
 * Statut d'un sinistre. Cycle de vie :
 * <pre>
 *   DECLARE -&gt; EN_ANALYSE -&gt; ACCEPTE -&gt; INDEMNISE
 *                         -&gt; REFUSE
 * </pre>
 * Les règles sont ici pour être les mêmes dans {@code ClaimService} et dans les JSP
 * ({@code ${claim.status.underReview}}).
 */
public enum ClaimStatus {
    /** Déclaré par le client, pas encore pris en charge. */
    DECLARE("Déclaré"),
    /** En cours d'analyse par un agent. */
    EN_ANALYSE("En analyse"),
    /** Accepté, en attente d'indemnisation. */
    ACCEPTE("Accepté"),
    /** Refusé (définitif). */
    REFUSE("Refusé"),
    /** Indemnisé (définitif). */
    INDEMNISE("Indemnisé");

    /** Libellé affiché ; {@code name()} reste la valeur des formulaires et de la base. */
    private final String label;

    /**
     * Associe le libellé affiché à la valeur.
     *
     * @param label libellé affiché
     */
    ClaimStatus(String label) { this.label = label; }

    /**
     * @return le libellé affiché à l'utilisateur
     */
    public String getLabel() { return label; }

    /**
     * Changement de statut autorisé par l'agent (bouton « Nouveau statut »).
     * {@code ACCEPTE → INDEMNISE} ne passe pas par ici : c'est l'indemnisation
     * ({@code ClaimService.indemnify}).
     *
     * @param next statut demandé
     * @return {@code true} si l'agent peut passer de ce statut à {@code next}
     */
    public boolean canMoveTo(ClaimStatus next) {
        return switch (this) {
            case DECLARE -> next == EN_ANALYSE;
            case EN_ANALYSE -> next == ACCEPTE || next == REFUSE;
            case ACCEPTE, REFUSE, INDEMNISE -> false;
        };
    }

    /**
     * Dossier pas encore tranché ({@code DECLARE} ou {@code EN_ANALYSE}) : le client peut encore
     * ajouter des pièces.
     *
     * @return {@code true} si le dossier est en cours d'examen
     */
    public boolean isUnderReview() {
        return this == DECLARE || this == EN_ANALYSE;
    }

    /**
     * Dossier en cours, pas encore clos : ni refusé, ni indemnisé (tableau de bord du client).
     *
     * @return {@code true} si le dossier n'est pas clos
     */
    public boolean isOpen() {
        return this != REFUSE && this != INDEMNISE;
    }
}
