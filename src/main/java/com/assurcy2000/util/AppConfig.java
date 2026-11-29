package com.assurcy2000.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Configuration de l'application, au même endroit pour la base, les pièces justificatives et l'assistant IA.
 * <p>
 * Chaque réglage est lu d'abord dans une variable d'environnement, puis dans les fichiers du classpath
 * {@code db.properties} puis {@code config.properties} (une clé de {@code config.properties} l'emporte).
 * Ces fichiers sont ignorés par Git.
 */
public final class AppConfig {

    /**
     * Fichiers de configuration lus, dans l'ordre (le dernier l'emporte).
     */
    private static final String[] FILES = {"db.properties", "config.properties"};
    /**
     * Réglages lus dans les fichiers, une seule fois au chargement de la classe.
     */
    private static final Properties PROPS = load();

    /**
     * Classe utilitaire : pas d'instance.
     */
    private AppConfig() {}

    /**
     * Lit les fichiers de configuration présents dans le classpath.
     *
     * @return les réglages lus (vide si aucun fichier n'existe)
     * @throws UncheckedIOException si un fichier existe mais ne peut pas être lu
     */
    private static Properties load() {
        Properties p = new Properties();
        for (String file : FILES) {
            try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(file)) {
                if (in != null) p.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException("Impossible de lire " + file, e);
            }
        }
        return p;
    }

    /**
     * Réglage obligatoire : variable d'environnement envVar, sinon clé key des fichiers de configuration.
     *
     * @param key    clé dans les fichiers de configuration
     * @param envVar nom de la variable d'environnement
     * @return la valeur du réglage
     * @throws IllegalStateException si le réglage n'est défini nulle part
     */
    private static String required(String key, String envVar) {
        return optional(key, envVar).orElseThrow(() -> new IllegalStateException("Configuration manquante : '"
                + key + "' dans db.properties (ou variable d'environnement " + envVar + ")"));
    }

    /**
     * Réglage facultatif : variable d'environnement envVar, sinon clé key ; vide si défini nulle part.
     *
     * @param key    clé dans les fichiers de configuration
     * @param envVar nom de la variable d'environnement
     * @return la valeur du réglage, sans espaces autour
     */
    private static Optional<String> optional(String key, String envVar) {
        String env = System.getenv(envVar);
        if (env != null && !env.isBlank()) return Optional.of(env.trim());
        String value = PROPS.getProperty(key);
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value.trim());
    }

    // ---------------------------------------------------------------- base de données (obligatoire)

    /**
     * @return l'URL JDBC de la base (variable {@code DB_URL} ou clé {@code db.url})
     * @throws IllegalStateException si elle n'est pas définie
     */
    public static String dbUrl()      { return required("db.url", "DB_URL"); }
    /**
     * @return l'utilisateur de la base (variable {@code DB_USER} ou clé {@code db.user})
     * @throws IllegalStateException s'il n'est pas défini
     */
    public static String dbUser()     { return required("db.user", "DB_USER"); }
    /**
     * @return le mot de passe de la base (variable {@code DB_PASSWORD} ou clé {@code db.password})
     * @throws IllegalStateException s'il n'est pas défini
     */
    public static String dbPassword() { return required("db.password", "DB_PASSWORD"); }

    // ---------------------------------------------------------------- pièces justificatives

    /**
     * Dossier des pièces justificatives (hors du WAR) : variable UPLOADS_DIR, sinon uploads.dir,
     * sinon ~/assurcy2000-uploads.
     *
     * @return le dossier des pièces justificatives
     */
    public static Path uploadsDir() {
        return optional("uploads.dir", "UPLOADS_DIR")
                .map(Path::of)
                .orElse(Path.of(System.getProperty("user.home"), "assurcy2000-uploads"));
    }

    // ---------------------------------------------------------------- assistant IA (facultatif)

    /**
     * Clé de l'API Gemini : variable GEMINI_API_KEY, sinon gemini.api.key. Vide : assistant indisponible.
     *
     * @return la clé de l'API, si elle est définie
     */
    public static Optional<String> geminiApiKey() { return optional("gemini.api.key", "GEMINI_API_KEY"); }

    /**
     * Modèle Gemini : variable GEMINI_MODEL, sinon gemini.model. Vide : modèle par défaut du client.
     *
     * @return le nom du modèle, s'il est défini
     */
    public static Optional<String> geminiModel() { return optional("gemini.model", "GEMINI_MODEL"); }
}
