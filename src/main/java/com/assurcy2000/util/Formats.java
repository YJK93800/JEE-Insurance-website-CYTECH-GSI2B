package com.assurcy2000.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Mise en forme française des valeurs écrites dans les messages côté Java (les JSP utilisent {@code <ui:date>}). */
public final class Formats {

    /** Date au format JJ/MM/AAAA, ex. 05/03/2026. */
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Formats() {}

    /**
     * Formate une date au format JJ/MM/AAAA.
     *
     * @param date date à formater (peut être {@code null})
     * @return la date formatée, ou une chaîne vide si {@code null}
     */
    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }
}
