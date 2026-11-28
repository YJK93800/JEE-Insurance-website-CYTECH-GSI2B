package com.assurcy2000.util;

/**
 * Noms des attributs de requête lus par les JSP pour afficher les erreurs d'un formulaire :
 *  - "errors"        : Map champ -> message, lue par le tag <ui:field> (posée par BaseServlet.rejectForm)
 *  - "globalError"   : message général, lu par flash.jspf
 * Les valeurs saisies sont réaffichées automatiquement par <ui:field> (via param[name]).
 */
public final class FormView {

    public static final String ERRORS = "errors";
    public static final String GLOBAL_ERROR = "globalError";

    private FormView() {}
}
