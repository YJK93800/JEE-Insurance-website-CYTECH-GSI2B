package com.assurcy2000.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Commentaire ajouté sur un sinistre (table {@code commentaire_sinistre}). */
@Entity
@Table(name = "commentaire_sinistre")
public class ClaimComment {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Texte du commentaire. */
    @Column(name = "contenu", nullable = false)
    private String content;

    /** Date et heure de création, remplies par la base. */
    @Column(name = "date_creation", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Sinistre commenté. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinistre_id", nullable = false)
    private Claim claim;

    /** Auteur du commentaire. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private User author;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected ClaimComment() { }

    /**
     * Crée un commentaire à enregistrer.
     *
     * @param content texte du commentaire
     * @param claim   sinistre commenté
     * @param author  auteur du commentaire
     */
    public ClaimComment(String content, Claim claim, User author) {
        this.content = content;
        this.claim = claim;
        this.author = author;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }
    /**
     * @return texte du commentaire
     */
    public String getContent() { return content; }
    /**
     * @param content texte du commentaire
     */
    public void setContent(String content) { this.content = content; }
    /**
     * @return date et heure de création, remplies par la base
     */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /**
     * @return sinistre commenté
     */
    public Claim getClaim() { return claim; }
    /**
     * @return auteur du commentaire
     */
    public User getAuthor() { return author; }
}
