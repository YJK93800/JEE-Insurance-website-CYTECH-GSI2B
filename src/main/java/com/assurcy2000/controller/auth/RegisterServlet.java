package com.assurcy2000.controller.auth;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.request.RegisterRequest;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.AuthService;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Création d'un compte client.
 * <p>
 * URL : {@code /register}, page publique (laissée passer par {@code AuthFilter}).
 * Les saisies sont vérifiées par la servlet avant tout enregistrement ; le
 * service vérifie ensuite ce qui demande la base (email déjà utilisé).
 */
@WebServlet("/register")
public class RegisterServlet extends BaseServlet {

    /** Service d'authentification, qui crée le compte. */
    private final AuthService authService = new AuthService();

    /**
     * Affiche le formulaire d'inscription.
     * <p>
     * Si l'utilisateur est déjà connecté, il est redirigé directement vers
     * l'accueil de son rôle.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser current = UserSession.currentUser(req);
        if (current != null) { redirect(req, resp, current.homePath()); return; }
        render(req, resp, Views.REGISTER);
    }

    /**
     * Traite le formulaire d'inscription.
     * <p>
     * Déroulement :
     * <ol>
     *   <li>la servlet vérifie le format de chaque champ (voir {@link #validate}) ;</li>
     *   <li>si tout est valide, le service crée le compte (et refuse un email déjà utilisé) ;</li>
     *   <li>en cas de succès, redirection vers {@code /login} avec un message de confirmation.</li>
     * </ol>
     * En cas d'erreur, le formulaire est réaffiché en 400 avec les messages sous
     * chaque champ et les valeurs déjà saisies, sauf les mots de passe.
     *
     * @param req  requête HTTP (champs {@code firstName}, {@code lastName}, {@code email},
     *             {@code phone}, {@code birthDate}, {@code address}, {@code password},
     *             {@code confirmation})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        RegisterRequest form = new RegisterRequest(
                RequestParams.get(req, "firstName"),
                RequestParams.get(req, "lastName"),
                RequestParams.get(req, "email"),
                RequestParams.get(req, "phone"),
                RequestParams.get(req, "birthDate"),
                RequestParams.get(req, "address"),
                RequestParams.raw(req, "password"),     // mot de passe : jamais de trim
                RequestParams.raw(req, "confirmation"));

        // 1. Vérification des saisies par la servlet, avant tout enregistrement (consigne, section 4)
        Map<String, String> errors = validate(form);

        // 2. Si le format est bon, le service vérifie ce qui demande la base (email déjà utilisé)
        if (errors.isEmpty()) {
            try {
                authService.register(form);
                UserSession.success(req, "Compte créé. Vous pouvez vous connecter.");
                redirect(req, resp, "/login");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }

        rejectForm(req, resp, errors);                     // erreurs lues par <ui:field> sous chaque champ
        req.setAttribute("form", new RegisterRequest(      // on réaffiche la saisie SANS les mots de passe
                form.firstName(), form.lastName(), form.email(), form.phone(),
                form.birthDate(), form.address(), "", ""));
        render(req, resp, Views.REGISTER);
    }

    /**
     * Vérifie le format de tous les champs du formulaire d'inscription.
     *
     * @param form données saisies par l'utilisateur
     * @return les erreurs trouvées (nom du champ → message), dans l'ordre du
     *         formulaire ; vide si tout est valide
     */
    private static Map<String, String> validate(RegisterRequest form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Validation.firstName(form.firstName(), errors);
        Validation.lastName(form.lastName(), errors);
        Validation.email(form.email(), errors);
        Validation.phone(form.phone(), errors);
        Validation.birthDate(form.birthDate(), errors);
        Validation.address(form.address(), errors);
        Validation.validatePassword(form.password(), form.passwordConfirm(), "password", "confirmation", errors);
        return errors;
    }
}