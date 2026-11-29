package com.assurcy2000.dto.request;


/**
 * Saisie du formulaire d'inscription ({@code auth/register.jsp}), telle qu'envoyée par le
 * navigateur : les valeurs sont vérifiées ensuite par {@code RegisterServlet} ({@code Validation}).
 *
 * @param firstName       prénom
 * @param lastName        nom
 * @param email           email
 * @param phone           téléphone
 * @param birthDate       date de naissance, encore sous forme de texte
 * @param address         adresse
 * @param password        mot de passe (jamais nettoyé des espaces)
 * @param passwordConfirm confirmation du mot de passe
 */
public record RegisterRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        String birthDate,
        String address,
        String password,
        String passwordConfirm) {
}
