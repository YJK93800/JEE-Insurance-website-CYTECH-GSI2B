package com.assurcy2000.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Lecture des paramètres d'une requête HTTP, nettoyés et convertis.
 * <p>
 * Aucune méthode ne renvoie d'erreur : une valeur absente ou invalide donne {@code ""} ou
 * {@code null}, et c'est à la servlet de décider si le champ était obligatoire.
 */
public final class RequestParams {
    /**
     * Classe utilitaire : pas d'instance.
     */
    private RequestParams() {}

    /**
     * Paramètre nettoyé des espaces, "" si absent.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre
     * @return la valeur sans espaces autour, ou {@code ""}
     */
    public static String get(HttpServletRequest req, String name) {
        return Strings.trimToEmpty(req.getParameter(name));
    }

    /**
     * Paramètre brut (sans trim), "" si absent. À utiliser pour les mots de passe.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre
     * @return la valeur telle qu'envoyée, ou {@code ""}
     */
    public static String raw(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value;
    }

    /**
     * Paramètre converti en Long, null si absent ou invalide.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre
     * @return le nombre, ou {@code null}
     */
    public static Long optionalLong(HttpServletRequest req, String name) {
        try {
            return Long.valueOf(get(req, name));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Paramètre converti en valeur d'enum (nom exact, ex. "ACTIF"), null si absent ou inconnu.
     *
     * @param req  requête HTTP
     * @param name nom du paramètre
     * @param type classe de l'enum
     * @param <E>  type de l'enum
     * @return la valeur de l'enum, ou {@code null}
     */
    public static <E extends Enum<E>> E optionalEnum(HttpServletRequest req, String name, Class<E> type) {
        String value = get(req, name);
        if (value.isEmpty()) return null;
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}