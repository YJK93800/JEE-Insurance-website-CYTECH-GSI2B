package com.assurcy2000.model;

import com.assurcy2000.model.enums.ContractStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Contrat d'assurance d'un client (table {@code contrat}).
 * <p>
 * Cycle de vie : voir {@link ContractStatus}. Un nouveau contrat est {@code EN_ATTENTE}.
 */
@Entity
@Table(name = "contrat")
public class Contract {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numéro unique du contrat (ex. {@code CTR-2026-0001}). */
    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String number;

    /** Date de début du contrat. */
    @Column(name = "date_debut", nullable = false)
    private LocalDate startDate;

    /** Date de fin du contrat. */
    @Column(name = "date_fin", nullable = false)
    private LocalDate endDate;

    /** Prime mensuelle. */
    @Column(name = "prime", nullable = false, precision = 10, scale = 2)
    private BigDecimal premium;

    /** Statut du contrat ({@code EN_ATTENTE} à la création). */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private ContractStatus status = ContractStatus.EN_ATTENTE;

    /** Client titulaire du contrat. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    /** Type d'assurance du contrat. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_assurance_id", nullable = false)
    private InsuranceType insuranceType;

    /** Agent qui a créé le contrat ({@code null} si inconnu). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User agent;

    // Renouvellement : le contrat dont celui-ci est la suite
    /** Contrat dont celui-ci est le renouvellement ({@code null} sinon). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contrat_precedent_id")
    private Contract previousContract;

    /** Date de résiliation ({@code null} si le contrat n'est pas résilié). */
    @Column(name = "date_resiliation")
    private LocalDate terminationDate;

    /** Motif de résiliation ({@code null} si le contrat n'est pas résilié). */
    @Column(name = "motif_resiliation")
    private String terminationReason;

    /** Date et heure de création, remplies par la base. */
    @Column(name = "date_creation", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Date et heure de la dernière modification, remplies par la base. */
    @Column(name = "date_modification", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @OrderBy("name") // garanties affichées par ordre alphabétique (détail, Mes garanties)
    @JoinTable(name = "contrat_garantie",
            joinColumns = @JoinColumn(name = "contrat_id"),
            inverseJoinColumns = @JoinColumn(name = "garantie_id"))
    /** Garanties souscrites, triées par nom. */
    private Set<Guarantee> guarantees = new HashSet<>();

    /** Constructeur sans argument, réservé à Hibernate. */
    protected Contract() { }

    /**
     * Crée un contrat (statut {@code EN_ATTENTE}).
     *
     * @param number        numéro unique du contrat
     * @param startDate     date de début
     * @param endDate       date de fin
     * @param premium       prime mensuelle
     * @param client        client titulaire
     * @param insuranceType type d'assurance
     */
    public Contract(String number, LocalDate startDate, LocalDate endDate, BigDecimal premium,
                    User client, InsuranceType insuranceType) {
        this.number = number;
        this.startDate = startDate;
        this.endDate = endDate;
        this.premium = premium;
        this.client = client;
        this.insuranceType = insuranceType;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return numéro unique du contrat (ex. {@code CTR-2026-0001})
     */
    public String getNumber() { return number; }
    /**
     * @param number numéro unique du contrat (ex. {@code CTR-2026-0001})
     */
    public void setNumber(String number) { this.number = number; }

    /**
     * @return date de début du contrat
     */
    public LocalDate getStartDate() { return startDate; }
    /**
     * @param startDate date de début du contrat
     */
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    /**
     * @return date de fin du contrat
     */
    public LocalDate getEndDate() { return endDate; }
    /**
     * @param endDate date de fin du contrat
     */
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    /**
     * @return prime mensuelle
     */
    public BigDecimal getPremium() { return premium; }
    /**
     * @param premium prime mensuelle
     */
    public void setPremium(BigDecimal premium) { this.premium = premium; }

    /**
     * @return statut du contrat ({@code EN_ATTENTE} à la création)
     */
    public ContractStatus getStatus() { return status; }
    /**
     * @param status statut du contrat ({@code EN_ATTENTE} à la création)
     */
    public void setStatus(ContractStatus status) { this.status = status; }

    /**
     * @return client titulaire du contrat
     */
    public User getClient() { return client; }
    /**
     * @param client client titulaire du contrat
     */
    public void setClient(User client) { this.client = client; }

    /**
     * @return type d'assurance du contrat
     */
    public InsuranceType getInsuranceType() { return insuranceType; }
    /**
     * @param insuranceType type d'assurance du contrat
     */
    public void setInsuranceType(InsuranceType insuranceType) { this.insuranceType = insuranceType; }

    /**
     * @return agent qui a créé le contrat ({@code null} si inconnu)
     */
    public User getAgent() { return agent; }
    /**
     * @param agent agent qui a créé le contrat ({@code null} si inconnu)
     */
    public void setAgent(User agent) { this.agent = agent; }

    /**
     * @return contrat dont celui-ci est le renouvellement ({@code null} sinon)
     */
    public Contract getPreviousContract() { return previousContract; }
    /**
     * @param previousContract contrat dont celui-ci est le renouvellement ({@code null} sinon)
     */
    public void setPreviousContract(Contract previousContract) { this.previousContract = previousContract; }

    /**
     * @return date de résiliation ({@code null} si le contrat n'est pas résilié)
     */
    public LocalDate getTerminationDate() { return terminationDate; }
    /**
     * @param terminationDate date de résiliation ({@code null} si le contrat n'est pas résilié)
     */
    public void setTerminationDate(LocalDate terminationDate) { this.terminationDate = terminationDate; }

    /**
     * @return motif de résiliation ({@code null} si le contrat n'est pas résilié)
     */
    public String getTerminationReason() { return terminationReason; }
    /**
     * @param terminationReason motif de résiliation ({@code null} si le contrat n'est pas résilié)
     */
    public void setTerminationReason(String terminationReason) { this.terminationReason = terminationReason; }

    /**
     * @return date et heure de création, remplies par la base
     */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /**
     * @return date et heure de la dernière modification, remplies par la base
     */
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    /**
     * @return garanties souscrites, triées par nom
     */
    public Set<Guarantee> getGuarantees() { return guarantees; }
    /**
     * @param guarantees garanties souscrites, triées par nom
     */
    public void setGuarantees(Set<Guarantee> guarantees) { this.guarantees = guarantees; }

    /**
     * Texte court pour les logs et le débogage.
     *
     * @return identifiant, numéro et statut
     */
    @Override
    public String toString() { return "Contract{id=" + id + ", number='" + number + "', status=" + status + "}"; }
}
