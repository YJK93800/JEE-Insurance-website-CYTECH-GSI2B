package com.assurcy2000.model;

import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.model.enums.ClaimType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Sinistre déclaré par un client sur un de ses contrats (table {@code sinistre}).
 * <p>
 * Cycle de vie : voir {@link ClaimStatus}. Un nouveau sinistre est {@code DECLARE}.
 */
@Entity
@Table(name = "sinistre")
public class Claim {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numéro unique du sinistre (ex. {@code SIN-2026-0001}). */
    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String number;

    /** Date à laquelle le sinistre a eu lieu. */
    @Column(name = "date_sinistre", nullable = false)
    private LocalDate claimDate;

    /** Description du sinistre par le client. */
    @Column(name = "description", nullable = false)
    private String description;

    /** Type de sinistre (vol, incendie…). */
    @Enumerated(EnumType.STRING)
    @Column(name = "type_sinistre", nullable = false, length = 30)
    private ClaimType type;

    /** Montant estimé des dégâts, saisi par le client. */
    @Column(name = "montant_estime", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedAmount;

    /** Montant versé au client ({@code null} tant qu'il n'est pas indemnisé). */
    @Column(name = "montant_indemnise", precision = 12, scale = 2)
    private BigDecimal indemnifiedAmount;

    /** Date de l'indemnisation ({@code null} tant qu'il n'est pas indemnisé). */
    @Column(name = "date_indemnisation")
    private LocalDate indemnificationDate;

    /** Statut du dossier ({@code DECLARE} à la création). */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private ClaimStatus status = ClaimStatus.DECLARE;

    /** Contrat concerné par le sinistre. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_id", nullable = false)
    private Contract contract;

    // Agent qui traite le dossier
    /** Agent qui traite le dossier ({@code null} tant qu'aucun agent ne l'a pris). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User agent;

    /** Date et heure de la déclaration, remplies par la base. */
    @Column(name = "date_declaration", insertable = false, updatable = false)
    private LocalDateTime declaredAt;

    /** Date et heure de la dernière modification, remplies par la base. */
    @Column(name = "date_modification", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected Claim() { }

    /**
     * Crée un sinistre à déclarer (statut {@code DECLARE}).
     *
     * @param number          numéro unique du sinistre
     * @param claimDate       date du sinistre
     * @param description     description du sinistre
     * @param type            type de sinistre
     * @param estimatedAmount montant estimé des dégâts
     * @param contract        contrat concerné
     */
    public Claim(String number, LocalDate claimDate, String description, ClaimType type,
                 BigDecimal estimatedAmount, Contract contract) {
        this.number = number;
        this.claimDate = claimDate;
        this.description = description;
        this.type = type;
        this.estimatedAmount = estimatedAmount;
        this.contract = contract;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return numéro unique du sinistre (ex. {@code SIN-2026-0001})
     */
    public String getNumber() { return number; }
    /**
     * @param number numéro unique du sinistre (ex. {@code SIN-2026-0001})
     */
    public void setNumber(String number) { this.number = number; }

    /**
     * @return date à laquelle le sinistre a eu lieu
     */
    public LocalDate getClaimDate() { return claimDate; }
    /**
     * @param claimDate date à laquelle le sinistre a eu lieu
     */
    public void setClaimDate(LocalDate claimDate) { this.claimDate = claimDate; }

    /**
     * @return description du sinistre par le client
     */
    public String getDescription() { return description; }
    /**
     * @param description description du sinistre par le client
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * @return type de sinistre (vol, incendie…)
     */
    public ClaimType getType() { return type; }
    /**
     * @param type type de sinistre (vol, incendie…)
     */
    public void setType(ClaimType type) { this.type = type; }

    /**
     * @return montant estimé des dégâts, saisi par le client
     */
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    /**
     * @param estimatedAmount montant estimé des dégâts, saisi par le client
     */
    public void setEstimatedAmount(BigDecimal estimatedAmount) { this.estimatedAmount = estimatedAmount; }

    /**
     * @return montant versé au client ({@code null} tant qu'il n'est pas indemnisé)
     */
    public BigDecimal getIndemnifiedAmount() { return indemnifiedAmount; }
    /**
     * @param indemnifiedAmount montant versé au client ({@code null} tant qu'il n'est pas indemnisé)
     */
    public void setIndemnifiedAmount(BigDecimal indemnifiedAmount) { this.indemnifiedAmount = indemnifiedAmount; }

    /**
     * @return date de l'indemnisation ({@code null} tant qu'il n'est pas indemnisé)
     */
    public LocalDate getIndemnificationDate() { return indemnificationDate; }
    /**
     * @param indemnificationDate date de l'indemnisation ({@code null} tant qu'il n'est pas indemnisé)
     */
    public void setIndemnificationDate(LocalDate indemnificationDate) { this.indemnificationDate = indemnificationDate; }

    /**
     * @return statut du dossier ({@code DECLARE} à la création)
     */
    public ClaimStatus getStatus() { return status; }
    /**
     * @param status statut du dossier ({@code DECLARE} à la création)
     */
    public void setStatus(ClaimStatus status) { this.status = status; }

    /**
     * @return contrat concerné par le sinistre
     */
    public Contract getContract() { return contract; }
    /**
     * @param contract contrat concerné par le sinistre
     */
    public void setContract(Contract contract) { this.contract = contract; }

    /**
     * @return agent qui traite le dossier ({@code null} tant qu'aucun agent ne l'a pris)
     */
    public User getAgent() { return agent; }
    /**
     * @param agent agent qui traite le dossier ({@code null} tant qu'aucun agent ne l'a pris)
     */
    public void setAgent(User agent) { this.agent = agent; }

    /**
     * @return date et heure de la déclaration, remplies par la base
     */
    public LocalDateTime getDeclaredAt() { return declaredAt; }
    /**
     * @return date et heure de la dernière modification, remplies par la base
     */
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    /**
     * Texte court pour les logs et le débogage.
     *
     * @return identifiant, numéro et statut
     */
    @Override
    public String toString() { return "Claim{id=" + id + ", number='" + number + "', status=" + status + "}"; }
}
