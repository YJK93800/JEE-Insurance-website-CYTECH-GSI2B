package com.assurcy2000.util;

/**
 * Noms des attributs de requête lus par les JSP pour afficher les erreurs d'un formulaire :
 * <ul>
 *   <li>{@code "errors"} : map champ → message, lue par le tag {@code <ui:field>}
 *       (posée par {@code BaseServlet.rejectForm}) ;</li>
 *   <li>{@code "globalError"} : message général, lu par {@code flash.jspf}.</li>
 * </ul>
 * Les valeurs saisies sont réaffichées automatiquement par {@code <ui:field>} (via {@code param[name]}).
 */
public final class FormView {

    /**
     * Attribut des erreurs par champ (map champ → message).
     */
    public static final String ERRORS = "errors";
    /**
     * Attribut du message d'erreur général du formulaire.
     */
    public static final String GLOBAL_ERROR = "globalError";

    /**
     * Classe de constantes : pas d'instance.
     */
    private FormView() {}
}
