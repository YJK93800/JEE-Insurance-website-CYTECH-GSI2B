package com.assurcy2000.model;

import com.assurcy2000.model.enums.PaymentMethod;
import com.assurcy2000.model.enums.PaymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Échéance de paiement d'un contrat (table {@code paiement}).
 * <p>
 * Une échéance est créée {@code EN_ATTENTE} ; elle devient {@code EFFECTUE} quand l'agent
 * enregistre le paiement, ou {@code EN_RETARD} si sa date est dépassée.
 */
@Entity
@Table(name = "paiement")
public class Payment {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Montant de l'échéance. */
    @Column(name = "montant", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** Date d'échéance. */
    @Column(name = "date_echeance", nullable = false)
    private LocalDate dueDate;

    /** Date du paiement ({@code null} tant que non payé). */
    @Column(name = "date_paiement")
    private LocalDate paymentDate;          // null tant que non payé

    /** Mode de paiement ({@code null} tant que non payé). */
    @Enumerated(EnumType.STRING)
    @Column(name = "mode_paiement", length = 20)
    private PaymentMethod method;

    /** Statut de l'échéance ({@code EN_ATTENTE} à la création). */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.EN_ATTENTE;

    /** Contrat concerné. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_id", nullable = false)
    private Contract contract;

    /** Utilisateur qui a enregistré le paiement ({@code null} tant que non payé). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enregistre_par_id")
    private User recordedBy;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected Payment() { }

    /**
     * Crée une échéance en attente.
     *
     * @param amount   montant
     * @param dueDate  date d'échéance
     * @param contract contrat concerné
     */
    public Payment(BigDecimal amount, LocalDate dueDate, Contract contract) {
        this.amount = amount;
        this.dueDate = dueDate;
        this.contract = contract;
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return montant de l'échéance
     */
    public BigDecimal getAmount() { return amount; }
    /**
     * @param amount montant de l'échéance
     */
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    /**
     * @return date d'échéance
     */
    public LocalDate getDueDate() { return dueDate; }
    /**
     * @param dueDate date d'échéance
     */
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    /**
     * @return date du paiement ({@code null} tant que non payé)
     */
    public LocalDate getPaymentDate() { return paymentDate; }
    /**
     * @param paymentDate date du paiement ({@code null} tant que non payé)
     */
    public void setPaymentDate(LocalDate paymentDate) { this.paymentDate = paymentDate; }

    /**
     * @return mode de paiement ({@code null} tant que non payé)
     */
    public PaymentMethod getMethod() { return method; }
    /**
     * @param method mode de paiement ({@code null} tant que non payé)
     */
    public void setMethod(PaymentMethod method) { this.method = method; }

    /**
     * @return statut de l'échéance ({@code EN_ATTENTE} à la création)
     */
    public PaymentStatus getStatus() { return status; }
    /**
     * @param status statut de l'échéance ({@code EN_ATTENTE} à la création)
     */
    public void setStatus(PaymentStatus status) { this.status = status; }

    /**
     * @return contrat concerné
     */
    public Contract getContract() { return contract; }
    /**
     * @param contract contrat concerné
     */
    public void setContract(Contract contract) { this.contract = contract; }

    /**
     * @return utilisateur qui a enregistré le paiement ({@code null} tant que non payé)
     */
    public User getRecordedBy() { return recordedBy; }
    /**
     * @param recordedBy utilisateur qui a enregistré le paiement ({@code null} tant que non payé)
     */
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }

    /**
     * Texte court pour les logs et le débogage.
     *
     * @return identifiant, numéro et statut
     */
    @Override
    public String toString() { return "Payment{id=" + id + ", amount=" + amount + ", status=" + status + "}"; }
}
