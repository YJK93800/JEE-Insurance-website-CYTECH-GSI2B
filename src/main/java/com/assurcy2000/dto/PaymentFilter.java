package com.assurcy2000.dto;

import com.assurcy2000.model.Payment;
import com.assurcy2000.model.enums.PaymentStatus;

import java.time.LocalDate;
import java.util.Comparator;

/**
 * Onglets des pages de paiements (client et agent), choisis par le paramètre {@code ?filter=…} :
 * <ul>
 *   <li>(aucun) {@link #HISTORY} : historique, tout ce qui est payé, annulé ou déjà dû
 *       (pas les échéances futures) ;</li>
 *   <li>{@code paid} {@link #PAID} : paiements effectués ;</li>
 *   <li>{@code pending} {@link #PENDING} : en attente, échéances dues à ce jour et non payées
 *       (en retard compris) ;</li>
 *   <li>{@code due} {@link #UPCOMING} : échéances à venir (date après aujourd'hui, non payées).</li>
 * </ul>
 * Un paiement non payé est soit « en attente » soit « à venir » selon sa date, jamais les deux.
 */
public enum PaymentFilter {
    /** Historique : payés, annulés ou déjà dus. */
    HISTORY("", "Historique"),
    /** Paiements effectués. */
    PAID("paid", "Effectués"),
    /** Échéances dues à ce jour et non payées. */
    PENDING("pending", "En attente"),
    /** Échéances à venir, non payées. */
    UPCOMING("due", "Échéances");

    /** Valeur du paramètre {@code filter} dans l'URL. */
    private final String param;
    /** Libellé de l'onglet. */
    private final String label;

    /**
     * @param param valeur du paramètre {@code filter} dans l'URL
     * @param label libellé de l'onglet
     */
    PaymentFilter(String param, String label) {
        this.param = param;
        this.label = label;
    }

    /**
     * @return la valeur de {@code ?filter=} dans l'URL ({@code ""} pour l'historique)
     */
    public String getParam() { return param; }
    /** @return le libellé de l'onglet */
    public String getLabel() { return label; }

    /**
     * Retrouve l'onglet correspondant à la valeur du paramètre {@code filter}.
     *
     * @param value valeur du paramètre (peut être vide ou inconnue)
     * @return l'onglet demandé, ou {@link #HISTORY} si le paramètre est absent ou inconnu
     */
    public static PaymentFilter fromParam(String value) {
        for (PaymentFilter f : values()) {
            if (f.param.equals(value)) return f;
        }
        return HISTORY;
    }

    /**
     * Indique si un paiement doit apparaître dans cet onglet.
     *
     * @param p     paiement à tester
     * @param today date du jour, qui sépare les échéances dues des échéances à venir
     * @return {@code true} si le paiement fait partie de l'onglet
     */
    public boolean accepts(Payment p, LocalDate today) {
        boolean unpaid = p.getStatus().isUnpaid();
        boolean dueNow = !p.getDueDate().isAfter(today);
        return switch (this) {
            case HISTORY -> !unpaid || dueNow;
            case PAID -> p.getStatus() == PaymentStatus.EFFECTUE;
            case PENDING -> unpaid && (dueNow || p.getStatus() == PaymentStatus.EN_RETARD);
            case UPCOMING -> unpaid && !dueNow && p.getStatus() != PaymentStatus.EN_RETARD;
        };
    }

    /**
     * Ordre d'affichage : le plus récent d'abord pour l'historique et les paiements effectués,
     * le plus ancien (le plus urgent) d'abord pour ce qui reste à payer.
     * <p>
     * Les paiements effectués sont triés par date de paiement (date d'échéance si elle manque),
     * les autres onglets par date d'échéance.
     *
     * @return le comparateur à utiliser pour trier les paiements de cet onglet
     */
    public Comparator<Payment> order() {
        Comparator<Payment> byDue = Comparator.comparing(Payment::getDueDate);
        return switch (this) {
            case PENDING, UPCOMING -> byDue;
            case PAID -> Comparator.comparing((Payment p) -> p.getPaymentDate() != null ? p.getPaymentDate() : p.getDueDate())
                    .reversed();
            case HISTORY -> byDue.reversed();
        };
    }
}
