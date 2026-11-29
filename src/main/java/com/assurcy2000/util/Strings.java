package com.assurcy2000.util;

/** Petites fonctions de nettoyage des chaînes saisies. */
public final class Strings {

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Strings() {} // classe utilitaire : pas d'instance

    /**
     * null → "", sinon la chaîne sans espaces autour.
     *
     * @param s chaîne (peut être {@code null})
     * @return la chaîne sans espaces autour, ou {@code ""}
     */
    public static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * null ou vide → null, sinon la chaîne sans espaces autour.
     *
     * @param s chaîne (peut être {@code null})
     * @return la chaîne sans espaces autour, ou {@code null} si elle est vide
     */
    public static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
