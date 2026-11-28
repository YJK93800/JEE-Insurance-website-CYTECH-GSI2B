package com.assurcy2000.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Mise en forme française des valeurs écrites dans les messages côté Java (les JSP utilisent <ui:date>). */
public final class Formats {

    /** Date au format JJ/MM/AAAA, ex. 05/03/2026. */
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formats() {}

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }
}
