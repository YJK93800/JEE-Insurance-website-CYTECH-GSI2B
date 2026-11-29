package com.assurcy2000.dto;

import java.time.LocalDateTime;

/**
 * Un message de la conversation avec l'assistant, affiché dans l'historique du client
 * ({@code client/history.jsp}).
 *
 * @param fromClient {@code true} si le message a été écrit par le client, {@code false} s'il vient de l'assistant
 * @param content    texte du message
 * @param sentAt     date et heure d'envoi
 */
public record ChatLine(boolean fromClient, String content, LocalDateTime sentAt) { }
