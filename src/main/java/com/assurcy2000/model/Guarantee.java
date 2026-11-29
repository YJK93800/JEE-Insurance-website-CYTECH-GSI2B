package com.assurcy2000.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Garantie du catalogue (table {@code garantie}), proposée par les types d'assurance
 * et souscrite dans les contrats.
 */
@Entity
@Table(name = "garantie")
public class Guarantee {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom unique de la garantie. */
    @Column(name = "nom", nullable = false, unique = true, length = 100)
    private String name;

    /** Description de la garantie. */
    @Column(name = "description")
    private String description;

    /** Montant maximal remboursé par sinistre ; null = pas de plafond. */
    @Column(name = "plafond", precision = 12, scale = 2)
    private BigDecimal coverageLimit;

    /** Somme restant à la charge du client par sinistre ; null = pas de franchise. */
    @Column(name = "franchise", precision = 12, scale = 2)
    private BigDecimal deductible;

    /** {@code true} si la garantie est proposée dans les formulaires. */
    @Column(name = "actif", nullable = false)
    private boolean active = true;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected Guarantee() { }

    /**
     * Crée une garantie sans plafond ni franchise.
     *
     * @param name        nom unique
     * @param description description
     */
    public Guarantee(String name, String description) {
        this.name = name;
        this.description = description;
    }

    /**
     * Crée une garantie avec plafond et franchise.
     *
     * @param name          nom unique
     * @param description   description
     * @param coverageLimit plafond ({@code null} = pas de plafond)
     * @param deductible    franchise ({@code null} = pas de franchise)
     */
    public Guarantee(String name, String description, BigDecimal coverageLimit, BigDecimal deductible) {
        this(name, description);
        this.coverageLimit = coverageLimit;
        this.deductible = deductible;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return nom unique de la garantie
     */
    public String getName() { return name; }
    /**
     * @param name nom unique de la garantie
     */
    public void setName(String name) { this.name = name; }

    /**
     * @return description de la garantie
     */
    public String getDescription() { return description; }
    /**
     * @param description description de la garantie
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * @return plafond : montant maximal remboursé par sinistre ({@code null} = pas de plafond)
     */
    public BigDecimal getCoverageLimit() { return coverageLimit; }
    /**
     * @param coverageLimit plafond : montant maximal remboursé par sinistre ({@code null} = pas de plafond)
     */
    public void setCoverageLimit(BigDecimal coverageLimit) { this.coverageLimit = coverageLimit; }

    /**
     * @return franchise : somme restant à la charge du client par sinistre ({@code null} = pas de franchise)
     */
    public BigDecimal getDeductible() { return deductible; }
    /**
     * @param deductible franchise : somme restant à la charge du client par sinistre ({@code null} = pas de franchise)
     */
    public void setDeductible(BigDecimal deductible) { this.deductible = deductible; }

    /**
     * @return {@code true} si la garantie est proposée dans les formulaires
     */
    public boolean isActive() { return active; }
    /**
     * @param active {@code true} si la garantie est proposée dans les formulaires
     */
    public void setActive(boolean active) { this.active = active; }

    /**
     * Deux garanties sont égales si elles ont le même identifiant ; une garantie
     * pas encore enregistrée (id {@code null}) n'est égale qu'à elle-même.
     *
     * @param o objet à comparer
     * @return {@code true} si c'est la même garantie
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Guarantee other)) return false;
        return id != null && id.equals(other.id);
    }

    /**
     * Valeur constante pour toutes les garanties : le hash ne change pas quand
     * l'id est attribué à l'enregistrement (nécessaire dans un {@code Set}).
     *
     * @return le hash de la classe
     */
    @Override
    public int hashCode() { return Guarantee.class.hashCode(); }

    /**
     * @return le nom de la garantie
     */
    @Override
    public String toString() { return name; }
}
