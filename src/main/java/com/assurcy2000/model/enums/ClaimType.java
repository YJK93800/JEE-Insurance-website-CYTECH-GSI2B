package com.assurcy2000.model.enums;

/** Type de sinistre, choisi par le client à la déclaration. */
public enum ClaimType {
    /** Vol. */
    VOL("Vol"),
    /** Incendie. */
    INCENDIE("Incendie"),
    /** Accident. */
    ACCIDENT("Accident"),
    /** Dégâts des eaux. */
    DEGATS_DES_EAUX("Dégâts des eaux"),
    /** Bris (de glace, de machine…). */
    BRIS("Bris"),
    /** Maladie. */
    MALADIE("Maladie"),
    /** Autre type de sinistre. */
    AUTRE("Autre");

    /** Libellé affiché (tag {@code <ui:claimType>}) ; {@code name()} reste la valeur des formulaires et de la base. */
    private final String label;

    /**
     * Associe le libellé affiché à la valeur.
     *
     * @param label libellé affiché
     */
    ClaimType(String label) { this.label = label; }

    /**
     * @return le libellé affiché à l'utilisateur
     */
    public String getLabel() { return label; }
}
