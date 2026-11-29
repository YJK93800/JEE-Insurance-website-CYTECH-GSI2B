package com.assurcy2000.dto;

import java.time.LocalDate;

/**
 * Une ligne de l'historique des demandes du client ({@code client/history.jsp}) :
 * une déclaration de sinistre, une souscription ou un renouvellement de contrat.
 *
 * @param date        date de la demande
 * @param type        nature de la demande (par exemple « Déclaration de sinistre »)
 * @param reference   numéro du sinistre ou du contrat
 * @param link        lien vers le détail, relatif à l'application (par exemple {@code /client/claims?id=3})
 * @param status      nom de l'enum du statut (sert de classe CSS au badge)
 * @param statusLabel libellé du statut affiché
 */
public record HistoryEntry(LocalDate date, String type, String reference, String link,
                           String status, String statusLabel) { }
