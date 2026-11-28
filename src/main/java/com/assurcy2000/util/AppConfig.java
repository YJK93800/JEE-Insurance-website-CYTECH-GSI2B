package com.assurcy2000.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Configuration de l'application, au même endroit pour la base, les pièces justificatives et l'assistant IA.
 * Chaque réglage est lu d'abord dans une variable d'environnement, puis dans les fichiers du classpath
 * db.properties puis config.properties (une clé de config.properties l'emporte). Ces fichiers sont ignorés par Git.
 */
public final class AppConfig {

    private static final String[] FILES = {"db.properties", "config.properties"};
    private static final Properties PROPS = load();

    private AppConfig() {}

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

    /** Réglage obligatoire : variable d'environnement envVar, sinon clé key des fichiers de configuration. */
    private static String required(String key, String envVar) {
        return optional(key, envVar).orElseThrow(() -> new IllegalStateException("Configuration manquante : '"
                + key + "' dans db.properties (ou variable d'environnement " + envVar + ")"));
    }

    /** Réglage facultatif : variable d'environnement envVar, sinon clé key ; vide si défini nulle part. */
    private static Optional<String> optional(String key, String envVar) {
        String env = System.getenv(envVar);
        if (env != null && !env.isBlank()) return Optional.of(env.trim());
        String value = PROPS.getProperty(key);
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value.trim());
    }

    // ---------------------------------------------------------------- base de données (obligatoire)

    public static String dbUrl()      { return required("db.url", "DB_URL"); }
    public static String dbUser()     { return required("db.user", "DB_USER"); }
    public static String dbPassword() { return required("db.password", "DB_PASSWORD"); }

    // ---------------------------------------------------------------- pièces justificatives

    /**
     * Dossier des pièces justificatives (hors du WAR) : variable UPLOADS_DIR, sinon uploads.dir,
     * sinon ~/assurcy2000-uploads.
     */
    public static Path uploadsDir() {
        return optional("uploads.dir", "UPLOADS_DIR")
                .map(Path::of)
                .orElse(Path.of(System.getProperty("user.home"), "assurcy2000-uploads"));
    }

    // ---------------------------------------------------------------- assistant IA (facultatif)

    /** Clé de l'API Gemini : variable GEMINI_API_KEY, sinon gemini.api.key. Vide : assistant indisponible. */
    public static Optional<String> geminiApiKey() { return optional("gemini.api.key", "GEMINI_API_KEY"); }

    /** Modèle Gemini : variable GEMINI_MODEL, sinon gemini.model. Vide : modèle par défaut du client. */
    public static Optional<String> geminiModel() { return optional("gemini.model", "GEMINI_MODEL"); }
}
