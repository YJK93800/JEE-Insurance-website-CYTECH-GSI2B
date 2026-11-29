package com.assurcy2000.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Type d'assurance (table {@code type_assurance}) : auto, habitation…, avec son prix de base
 * et les garanties qu'il propose.
 */
@Entity
@Table(name = "type_assurance")
public class InsuranceType {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom unique du type. */
    @Column(name = "nom", nullable = false, unique = true, length = 100)
    private String name;

    /** Description du type. */
    @Column(name = "description")
    private String description;

    /** Prix de base, utilisé comme prime quand l'agent n'en saisit pas. */
    @Column(name = "prix_base", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    /** {@code true} si le type est proposé pour un nouveau contrat. */
    @Column(name = "actif", nullable = false)
    private boolean active = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @OrderBy("name")
    @JoinTable(name = "type_assurance_garantie",
            joinColumns = @JoinColumn(name = "type_assurance_id"),
            inverseJoinColumns = @JoinColumn(name = "garantie_id"))
    /** Garanties proposées avec ce type, triées par nom. */
    private Set<Guarantee> guarantees = new HashSet<>();

    /** Constructeur sans argument, réservé à Hibernate. */
    protected InsuranceType() { }

    /**
     * Crée un type d'assurance actif, sans garantie.
     *
     * @param name        nom unique
     * @param description description
     * @param basePrice   prix de base
     */
    public InsuranceType(String name, String description, BigDecimal basePrice) {
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return nom unique du type
     */
    public String getName() { return name; }
    /**
     * @param name nom unique du type
     */
    public void setName(String name) { this.name = name; }

    /**
     * @return description du type
     */
    public String getDescription() { return description; }
    /**
     * @param description description du type
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * @return prix de base, utilisé comme prime quand l'agent n'en saisit pas
     */
    public BigDecimal getBasePrice() { return basePrice; }
    /**
     * @param basePrice prix de base, utilisé comme prime quand l'agent n'en saisit pas
     */
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }

    /**
     * @return {@code true} si le type est proposé pour un nouveau contrat
     */
    public boolean isActive() { return active; }
    /**
     * @param active {@code true} si le type est proposé pour un nouveau contrat
     */
    public void setActive(boolean active) { this.active = active; }

    /**
     * @return garanties proposées avec ce type, triées par nom
     */
    public Set<Guarantee> getGuarantees() { return guarantees; }
    /**
     * @param guarantees garanties proposées avec ce type, triées par nom
     */
    public void setGuarantees(Set<Guarantee> guarantees) { this.guarantees = guarantees; }

    /**
     * @return le nom du type
     */
    @Override
    public String toString() { return name; }
}
