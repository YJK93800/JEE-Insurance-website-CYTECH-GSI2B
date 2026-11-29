package com.assurcy2000.model;

import com.assurcy2000.model.enums.MessageRole;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Message échangé entre un client et l'assistant IA (table {@code message_ia}).
 * <p>
 * Sert à garder l'historique de la conversation, affiché dans l'historique du client
 * et renvoyé à l'IA comme contexte.
 */
@Entity
@Table(name = "message_ia")
public class AiMessage {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Auteur du message : le client ({@code USER}) ou l'assistant ({@code ASSISTANT}). */
    @Enumerated(EnumType.STRING)
    @Column(name = "role_message", nullable = false, length = 10)
    private MessageRole role;               // USER ou ASSISTANT

    /** Texte du message. */
    @Column(name = "contenu", nullable = false)
    private String content;

    /** Date et heure d'envoi, remplies par la base. */
    @Column(name = "date_message", insertable = false, updatable = false)
    private LocalDateTime sentAt;

    /** Client à qui appartient la conversation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected AiMessage() { }

    /**
     * Crée un message à enregistrer.
     *
     * @param client  client à qui appartient la conversation
     * @param role    auteur du message
     * @param content texte du message
     */
    public AiMessage(User client, MessageRole role, String content) {
        this.client = client;
        this.role = role;
        this.content = content;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }
    /**
     * @return auteur du message : le client ({@code USER}) ou l'assistant ({@code ASSISTANT})
     */
    public MessageRole getRole() { return role; }
    /**
     * @return texte du message
     */
    public String getContent() { return content; }
    /**
     * @return date et heure d'envoi, remplies par la base
     */
    public LocalDateTime getSentAt() { return sentAt; }
    /**
     * @return client à qui appartient la conversation
     */
    public User getClient() { return client; }
}
