package com.assurcy2000.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Pièce justificative jointe à un sinistre (table {@code piece_justificative}).
 * <p>
 * Le fichier lui-même est stocké sur le serveur ; la base ne garde que ses informations
 * et son emplacement.
 */
@Entity
@Table(name = "piece_justificative")
public class ClaimAttachment {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom d'origine du fichier, donné par le navigateur. */
    @Column(name = "nom_fichier", nullable = false)
    private String fileName;

    /** Emplacement du fichier sur le serveur. */
    @Column(name = "chemin", nullable = false, length = 500)
    private String path;                 // emplacement du fichier sur le serveur

    /** Type MIME du fichier (ex. {@code application/pdf}). */
    @Column(name = "type_mime", length = 100)
    private String mimeType;

    /** Taille du fichier en octets. */
    @Column(name = "taille_octets")
    private Long sizeBytes;

    /** Date et heure d'ajout, remplies par la base. */
    @Column(name = "date_ajout", insertable = false, updatable = false)
    private LocalDateTime addedAt;

    /** Sinistre auquel la pièce est jointe. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinistre_id", nullable = false)
    private Claim claim;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected ClaimAttachment() { }

    /**
     * Crée une pièce justificative à enregistrer.
     *
     * @param fileName  nom d'origine du fichier
     * @param path      emplacement du fichier sur le serveur
     * @param mimeType  type MIME du fichier
     * @param sizeBytes taille du fichier en octets
     * @param claim     sinistre auquel la pièce est jointe
     */
    public ClaimAttachment(String fileName, String path, String mimeType, Long sizeBytes, Claim claim) {
        this.fileName = fileName;
        this.path = path;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.claim = claim;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }
    /**
     * @return nom d'origine du fichier, donné par le navigateur
     */
    public String getFileName() { return fileName; }
    /**
     * @return emplacement du fichier sur le serveur
     */
    public String getPath() { return path; }
    /**
     * @return type MIME du fichier (ex. {@code application/pdf})
     */
    public String getMimeType() { return mimeType; }
    /**
     * @return taille du fichier en octets
     */
    public Long getSizeBytes() { return sizeBytes; }
    /**
     * @return date et heure d'ajout, remplies par la base
     */
    public LocalDateTime getAddedAt() { return addedAt; }
    /**
     * @return sinistre auquel la pièce est jointe
     */
    public Claim getClaim() { return claim; }
}
