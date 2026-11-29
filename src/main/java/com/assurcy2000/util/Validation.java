package com.assurcy2000.util;

import com.assurcy2000.dto.request.UploadedFile;
import com.assurcy2000.model.enums.ClaimType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Règles de validation des saisies, appelées par les servlets avant tout enregistrement.
 * Chaque méthode ajoute son erreur dans la map (clé = nom du champ dans la JSP)
 * et renvoie la valeur nettoyée.
 * <p>
 * Les limites correspondent aux colonnes des tables ({@code V1__init_schema.sql})
 * et aux attributs maxlength / pattern des JSP : garder les trois en accord.
 */
public final class Validation {

    /**
     * Longueur maximale du nom et du prénom.
     */
    public static final int NAME_MAX = 80;       // utilisateur.nom / prenom VARCHAR(80)
    /**
     * Longueur maximale de l'email.
     */
    public static final int EMAIL_MAX = 150;     // utilisateur.email VARCHAR(150)
    /**
     * Longueur maximale de l'adresse.
     */
    public static final int ADDRESS_MAX = 255;   // utilisateur.adresse VARCHAR(255)
    /**
     * Âge minimal pour créer un compte.
     */
    public static final int MIN_AGE = 18;
    /**
     * Longueur minimale du mot de passe.
     */
    public static final int PASSWORD_MIN = 8;
    /**
     * Longueur maximale du mot de passe (limite de BCrypt).
     */
    public static final int PASSWORD_MAX = 72;   // limite de BCrypt
    /**
     * Longueur maximale du nom d'une garantie.
     */
    public static final int GUARANTEE_NAME_MAX = 100; // garantie.nom VARCHAR(100)
    /**
     * Longueur maximale du nom d'un type d'assurance.
     */
    public static final int INSURANCE_TYPE_NAME_MAX = 100; // type_assurance.nom VARCHAR(100)
    /**
     * Longueur maximale du motif de résiliation.
     */
    public static final int TERMINATION_REASON_MAX = 255;  // contrat.motif_resiliation VARCHAR(255)
    /**
     * Longueur maximale d'une description de garantie ou de type d'assurance.
     */
    public static final int DESCRIPTION_MAX = 500;    // description TEXT, limitée dans les formulaires
    /**
     * Longueur minimale de la description d'un sinistre.
     */
    public static final int CLAIM_DESCRIPTION_MIN = 10;
    /**
     * Longueur maximale de la description d'un sinistre et d'un commentaire d'agent.
     */
    public static final int LONG_TEXT_MAX = 2000;     // description d'un sinistre, commentaire d'agent
    /**
     * Montant maximal d'un sinistre (estimation et indemnisation), en euros.
     */
    public static final BigDecimal CLAIM_AMOUNT_MAX = new BigDecimal("10000000"); // montant estimé et indemnisation
    /**
     * Prix de base maximal d'un type d'assurance, en euros.
     */
    public static final BigDecimal BASE_PRICE_MAX = new BigDecimal("100000");     // type_assurance.prix_base DECIMAL(10,2)
    /**
     * Prime maximale d'un contrat, en euros.
     */
    public static final BigDecimal PREMIUM_MAX = new BigDecimal("99999999.99");   // contrat.prime DECIMAL(10,2)
    /**
     * Plafond et franchise maximaux d'une garantie, en euros.
     */
    public static final BigDecimal GUARANTEE_AMOUNT_MAX = new BigDecimal("100000000"); // plafond et franchise DECIMAL(12,2)

    /** Même expression que l'attribut pattern des champs téléphone des JSP (20 caractères max = VARCHAR(20)). */
    public static final String PHONE_PATTERN = "[+0-9][0-9 .]{5,19}";

    /**
     * Expression compilée du téléphone.
     */
    private static final Pattern PHONE = Pattern.compile(PHONE_PATTERN);
    /**
     * Format simple d'un email : texte@texte.texte, sans espace.
     */
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Validation() {} // classe utilitaire : pas d'instance

    /**
     * Prénom obligatoire (champ {@code "firstName"}).
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le prénom sans espaces autour
     */
    public static String firstName(String value, Map<String, String> errors) {
        return requiredText(value, "firstName", "Le prénom", NAME_MAX, errors);
    }

    /**
     * Nom obligatoire (champ {@code "lastName"}).
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le nom sans espaces autour
     */
    public static String lastName(String value, Map<String, String> errors) {
        return requiredText(value, "lastName", "Le nom", NAME_MAX, errors);
    }

    /**
     * Nom d'une garantie, obligatoire (champ "name").
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le nom sans espaces autour
     */
    public static String guaranteeName(String value, Map<String, String> errors) {
        return requiredText(value, "name", "Le nom", GUARANTEE_NAME_MAX, errors);
    }

    /**
     * Nom d'un type d'assurance, obligatoire (champ "name").
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le nom sans espaces autour
     */
    public static String insuranceTypeName(String value, Map<String, String> errors) {
        return requiredText(value, "name", "Le nom", INSURANCE_TYPE_NAME_MAX, errors);
    }

    /**
     * Description facultative (champ "description") : renvoie null si vide.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return la description sans espaces autour, ou {@code null}
     */
    public static String description(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) return null;
        if (v.length() > DESCRIPTION_MAX) errors.put("description", "La description est trop longue (" + DESCRIPTION_MAX + " caractères max).");
        return v;
    }

    /**
     * Email obligatoire, renvoyé en minuscules.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return l'email en minuscules
     */
    public static String email(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value).toLowerCase();
        if (v.isEmpty()) errors.put("email", "L'email est obligatoire.");
        else if (v.length() > EMAIL_MAX || !EMAIL.matcher(v).matches()) errors.put("email", "L'email n'est pas valide.");
        return v;
    }

    /**
     * Téléphone facultatif : renvoie null si vide.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le téléphone, ou {@code null}
     */
    public static String phone(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) return null;
        if (!PHONE.matcher(v).matches()) errors.put("phone", "Le numéro de téléphone n'est pas valide.");
        return v;
    }

    /**
     * Adresse facultative : renvoie null si vide.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return l'adresse, ou {@code null}
     */
    public static String address(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) return null;
        if (v.length() > ADDRESS_MAX) errors.put("address", "L'adresse est trop longue (" + ADDRESS_MAX + " caractères max).");
        return v;
    }

    /**
     * Date de naissance obligatoire (format AAAA-MM-JJ du champ date), au moins 18 ans. Renvoie null si invalide.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return la date de naissance, ou {@code null}
     */
    public static LocalDate birthDate(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) {
            errors.put("birthDate", "La date de naissance est obligatoire.");
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(v);
            if (date.isAfter(LocalDate.now().minusYears(MIN_AGE))) {
                errors.put("birthDate", "Vous devez avoir au moins " + MIN_AGE + " ans.");
            } else if (date.isBefore(LocalDate.now().minusYears(120))) {
                errors.put("birthDate", "La date de naissance n'est pas valide.");
            }
            return date;
        } catch (DateTimeParseException e) {
            errors.put("birthDate", "La date de naissance n'est pas valide.");
            return null;
        }
    }

    /**
     * Montant en euros saisi dans un formulaire : accepte la virgule ou le point ("12,50" ou "12.50").
     * Doit être strictement positif, au plus égal à max, avec 2 décimales au maximum.
     * Champ vide : erreur si required, sinon null (ex. prime vide = prix de base du type).
     * Renvoie null si le montant est absent ou invalide.
     *
     * @param value    valeur saisie
     * @param field    nom du champ (clé de l'erreur)
     * @param label    début du message d'erreur, ex. {@code "Le montant"}, {@code "La prime"}
     * @param max      montant maximal accepté
     * @param required {@code true} si le champ est obligatoire
     * @param errors   erreurs de saisie, complétées par cette méthode
     * @return le montant, ou {@code null}
     */
    public static BigDecimal amount(String value, String field, String label, BigDecimal max,
                                    boolean required, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value).replace(',', '.');
        if (v.isEmpty()) {
            if (required) errors.put(field, label + " est obligatoire.");
            return null;
        }
        try {
            BigDecimal amount = new BigDecimal(v);
            if (amount.signum() <= 0 || amount.scale() > 2) {
                errors.put(field, label + " doit être un montant positif (2 décimales max).");
                return null;
            }
            if (amount.compareTo(max) > 0) {
                errors.put(field, label + " ne peut pas dépasser " + max.toPlainString() + " €.");
                return null;
            }
            return amount;
        } catch (NumberFormatException e) {
            errors.put(field, label + " n'est pas valide.");
            return null;
        }
    }

    /**
     * Date obligatoire au format AAAA-MM-JJ (champ date HTML). Renvoie null si absente ou invalide.
     *
     * @param value  valeur saisie
     * @param field  nom du champ (clé de l'erreur)
     * @param label  début du message d'erreur, ex. {@code "La date de début"}
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return la date, ou {@code null}
     */
    public static LocalDate requiredDate(String value, String field, String label, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) {
            errors.put(field, label + " est obligatoire.");
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            errors.put(field, label + " n'est pas valide.");
            return null;
        }
    }

    /**
     * Identifiants cochés dans une liste de cases (ex. "guaranteeIds"), dans l'ordre reçu, sans doublon.
     * Une valeur non numérique ajoute message sous la clé field. values peut être null (rien de coché).
     *
     * @param values  valeurs reçues ({@code null} si rien n'est coché)
     * @param field   nom du champ (clé de l'erreur)
     * @param message message en cas de valeur non numérique
     * @param errors  erreurs de saisie, complétées par cette méthode
     * @return les identifiants, sans doublon
     */
    public static Set<Long> ids(String[] values, String field, String message, Map<String, String> errors) {
        Set<Long> ids = new LinkedHashSet<>();
        if (values == null) return ids;
        for (String v : values) {
            try {
                ids.add(Long.valueOf(Strings.trimToEmpty(v)));
            } catch (NumberFormatException e) {
                errors.put(field, message);
            }
        }
        return ids;
    }

    /**
     * Motif de résiliation d'un contrat (champ "terminationReason") : obligatoire, 255 caractères max.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le motif sans espaces autour
     */
    public static String terminationReason(String value, Map<String, String> errors) {
        return requiredText(value, "terminationReason", "Le motif", TERMINATION_REASON_MAX, errors);
    }

    /**
     * Identifiant choisi dans une liste (contrat…) : obligatoire et numérique. Renvoie null si invalide.
     *
     * @param value   valeur saisie
     * @param field   nom du champ (clé de l'erreur)
     * @param message message en cas d'erreur
     * @param errors  erreurs de saisie, complétées par cette méthode
     * @return l'identifiant, ou {@code null}
     */
    public static Long requiredId(String value, String field, String message, Map<String, String> errors) {
        try {
            return Long.valueOf(Strings.trimToEmpty(value));
        } catch (NumberFormatException e) {
            errors.put(field, message);
            return null;
        }
    }

    // ---------------------------------------------------------------- sinistres

    /**
     * Date du sinistre (champ "claimDate") : obligatoire, format AAAA-MM-JJ, pas dans le futur. Null si invalide.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return la date, ou {@code null}
     */
    public static LocalDate claimDate(String value, Map<String, String> errors) {
        LocalDate date = requiredDate(value, "claimDate", "La date du sinistre", errors);
        if (date != null && date.isAfter(LocalDate.now())) {
            errors.put("claimDate", "La date du sinistre ne peut pas être dans le futur.");
        }
        return date;
    }

    /**
     * Type de sinistre (champ "type") : une valeur de ClaimType. Null si invalide.
     *
     * @param value valeur saisie (nom de l'enum)
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le type, ou {@code null}
     */
    public static ClaimType claimType(String value, Map<String, String> errors) {
        try {
            return ClaimType.valueOf(Strings.trimToEmpty(value));
        } catch (IllegalArgumentException e) {
            errors.put("type", "Type de sinistre invalide.");
            return null;
        }
    }

    /**
     * Description d'un sinistre (champ "description") : 10 à 2000 caractères.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return la description sans espaces autour
     */
    public static String claimDescription(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.length() < CLAIM_DESCRIPTION_MIN) {
            errors.put("description", "Décrivez le sinistre (" + CLAIM_DESCRIPTION_MIN + " caractères minimum).");
        } else if (v.length() > LONG_TEXT_MAX) {
            errors.put("description", "Description trop longue (" + LONG_TEXT_MAX + " caractères max).");
        }
        return v;
    }

    /**
     * Commentaire d'un agent sur un sinistre (champ "content") : 2 à 2000 caractères.
     *
     * @param value valeur saisie
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le commentaire sans espaces autour
     */
    public static String comment(String value, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.length() < 2) errors.put("content", "Écrivez un commentaire.");
        else if (v.length() > LONG_TEXT_MAX) errors.put("content", "Commentaire trop long (" + LONG_TEXT_MAX + " caractères max).");
        return v;
    }

    /**
     * Pièces justificatives (champ "attachments") : nombre (avec celles déjà jointes), taille, et type réel
     * (PDF, JPEG, PNG reconnus à leurs premiers octets). S'arrête à la première erreur.
     * Renvoie le type de chaque fichier, dans le même ordre (liste incomplète en cas d'erreur).
     *
     * @param files           fichiers envoyés
     * @param alreadyAttached nombre de pièces déjà jointes au sinistre
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le type réel de chaque fichier accepté
     */
    public static List<AttachmentStorage.Kind> attachments(List<UploadedFile> files, long alreadyAttached,
                                                           Map<String, String> errors) {
        List<AttachmentStorage.Kind> kinds = new ArrayList<>();
        if (alreadyAttached + files.size() > AttachmentStorage.MAX_FILES) {
            errors.put("attachments", AttachmentStorage.MAX_FILES + " pièces justificatives maximum par sinistre"
                    + (alreadyAttached > 0 ? " (" + alreadyAttached + " déjà jointe(s))." : "."));
            return kinds;
        }
        for (UploadedFile file : files) {
            String name = fileName(file.name());
            if (file.size() <= 0) {
                errors.put("attachments", "« " + name + " » est vide.");
                break;
            }
            if (file.size() > AttachmentStorage.MAX_SIZE) {
                errors.put("attachments", "« " + name + " » dépasse 5 Mo.");
                break;
            }
            Optional<AttachmentStorage.Kind> kind = AttachmentStorage.detect(file);
            if (kind.isEmpty()) {
                errors.put("attachments", "« " + name + " » n'est pas un PDF, un JPG ou un PNG.");
                break;
            }
            kinds.add(kind.get());
        }
        return kinds;
    }

    /**
     * Nom de fichier affichable : sans chemin (certains navigateurs l'envoient), sans caractères de contrôle, 255 max.
     *
     * @param raw nom envoyé par le navigateur (peut être {@code null})
     * @return le nom nettoyé, ou {@code "fichier"} s'il est vide
     */
    public static String fileName(String raw) {
        String name = raw == null ? "" : raw;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        name = name.replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) name = "fichier";
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    /**
     * Vérifie le mot de passe et sa confirmation : {@value #PASSWORD_MIN} à {@value #PASSWORD_MAX}
     * caractères, dont au moins un chiffre, et confirmation identique.
     * Ajoute les erreurs dans la map, sous les noms de champs donnés.
     *
     * @param password          mot de passe saisi (peut être {@code null})
     * @param confirmation      confirmation saisie
     * @param passwordField     nom du champ du mot de passe
     * @param confirmationField nom du champ de la confirmation
     * @param errors            erreurs de saisie, complétées par cette méthode
     */
    public static void validatePassword(String password, String confirmation,
                                        String passwordField, String confirmationField,
                                        Map<String, String> errors) {
        if (password == null) password = "";
        if (password.length() < PASSWORD_MIN || !password.matches(".*\\d.*"))
            errors.put(passwordField, PASSWORD_MIN + " caractères minimum, dont un chiffre.");
        else if (password.length() > PASSWORD_MAX)
            errors.put(passwordField, PASSWORD_MAX + " caractères maximum.");

        if (!password.equals(confirmation))
            errors.put(confirmationField, "Les mots de passe ne correspondent pas.");
    }

    /**
     * Texte obligatoire, avec une longueur maximale.
     *
     * @param value  valeur saisie
     * @param field  nom du champ (clé de l'erreur)
     * @param label  début du message d'erreur, ex. {@code "Le nom"}
     * @param max    longueur maximale
     * @param errors erreurs de saisie, complétées par cette méthode
     * @return le texte sans espaces autour
     */
    private static String requiredText(String value, String field, String label, int max, Map<String, String> errors) {
        String v = Strings.trimToEmpty(value);
        if (v.isEmpty()) errors.put(field, label + " est obligatoire.");
        else if (v.length() > max) errors.put(field, label + " est trop long (" + max + " caractères max).");
        return v;
    }
}
