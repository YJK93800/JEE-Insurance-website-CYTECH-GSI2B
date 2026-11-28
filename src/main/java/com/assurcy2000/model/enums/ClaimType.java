package com.assurcy2000.model.enums;

public enum ClaimType {
    VOL("Vol"),
    INCENDIE("Incendie"),
    ACCIDENT("Accident"),
    DEGATS_DES_EAUX("Dégâts des eaux"),
    BRIS("Bris"),
    MALADIE("Maladie"),
    AUTRE("Autre");

    /** Libellé affiché (tag <ui:claimType>) ; name() reste la valeur des formulaires et de la base. */
    private final String label;

    ClaimType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
