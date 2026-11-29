package com.assurcy2000.model;

import com.assurcy2000.model.enums.ClaimStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Changement de statut d'un sinistre (table {@code historique_sinistre}).
 * <p>
 * Une ligne est ajoutée à chaque changement, y compris à la déclaration ; elle sert à
 * afficher la chronologie du dossier.
 */
@Entity
@Table(name = "historique_sinistre")
public class ClaimHistory {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Statut avant le changement ({@code null} à la déclaration). */
    @Enumerated(EnumType.STRING)
    @Column(name = "ancien_statut", length = 20)
    private ClaimStatus oldStatus;          // null à la déclaration

    /** Statut après le changement. */
    @Enumerated(EnumType.STRING)
    @Column(name = "nouveau_statut", nullable = false, length = 20)
    private ClaimStatus newStatus;

    /** Date et heure du changement, remplies par la base. */
    @Column(name = "date_changement", insertable = false, updatable = false)
    private LocalDateTime changedAt;

    /** Sinistre concerné. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinistre_id", nullable = false)
    private Claim claim;

    /** Utilisateur qui a fait le changement ({@code null} si inconnu). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modifie_par_id")
    private User changedBy;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected ClaimHistory() { }

    /**
     * Crée une entrée d'historique à enregistrer.
     *
     * @param claim     sinistre concerné
     * @param oldStatus statut avant le changement ({@code null} à la déclaration)
     * @param newStatus statut après le changement
     * @param changedBy utilisateur qui fait le changement
     */
    public ClaimHistory(Claim claim, ClaimStatus oldStatus, ClaimStatus newStatus, User changedBy) {
        this.claim = claim;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }
    /**
     * @return statut avant le changement ({@code null} à la déclaration)
     */
    public ClaimStatus getOldStatus() { return oldStatus; }
    /**
     * @return statut après le changement
     */
    public ClaimStatus getNewStatus() { return newStatus; }
    /**
     * @return date et heure du changement, remplies par la base
     */
    public LocalDateTime getChangedAt() { return changedAt; }
    /**
     * @return sinistre concerné
     */
    public Claim getClaim() { return claim; }
    /**
     * @return utilisateur qui a fait le changement ({@code null} si inconnu)
     */
    public User getChangedBy() { return changedBy; }
}
