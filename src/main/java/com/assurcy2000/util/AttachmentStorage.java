package com.assurcy2000.util;

import com.assurcy2000.dto.request.UploadedFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/**
 * Stockage des pièces justificatives sur le disque, hors du WAR (dossier {@code uploads.dir} de
 * {@code db.properties}), pour qu'elles survivent aux redéploiements.
 * <p>
 * Chaque fichier est enregistré sous un nom aléatoire : {@code claims/{idSinistre}/{uuid}.{ext}}.
 * La base ne garde que ce chemin relatif ; le nom d'origine est seulement affiché.
 */
public class AttachmentStorage {

    /**
     * Taille maximale d'un fichier : 5 Mo.
     */
    public static final long MAX_SIZE = 5L * 1024 * 1024;   // 5 Mo par fichier
    /**
     * Nombre maximal de pièces par sinistre.
     */
    public static final int MAX_FILES = 5;                   // par sinistre

    /** Types acceptés, reconnus à leurs premiers octets (pas au nom ni au Content-Type du navigateur). */
    public enum Kind {
        /**
         * Document PDF.
         */
        PDF("application/pdf", "pdf", new byte[] {'%', 'P', 'D', 'F', '-'}),
        /**
         * Image JPEG.
         */
        JPEG("image/jpeg", "jpg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
        /**
         * Image PNG.
         */
        PNG("image/png", "png", new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

        /**
         * Type MIME envoyé au navigateur.
         */
        private final String mimeType;
        /**
         * Extension du fichier enregistré.
         */
        private final String extension;
        /**
         * Premiers octets qui identifient le format.
         */
        private final byte[] signature;

        /**
         * @param mimeType  type MIME envoyé au navigateur
         * @param extension extension du fichier enregistré
         * @param signature premiers octets qui identifient le format
         */
        Kind(String mimeType, String extension, byte[] signature) {
            this.mimeType = mimeType;
            this.extension = extension;
            this.signature = signature;
        }

        /**
         * @return le type MIME (ex. {@code application/pdf})
         */
        public String mimeType() { return mimeType; }
        /**
         * @return l'extension, sans le point (ex. {@code pdf})
         */
        public String extension() { return extension; }
    }

    /**
     * Dossier racine du stockage (chemin absolu normalisé).
     */
    private final Path root;

    /**
     * Stockage dans le dossier configuré ({@code AppConfig.uploadsDir()}).
     */
    public AttachmentStorage() { this(AppConfig.uploadsDir()); }

    /**
     * @param root dossier racine du stockage (un dossier temporaire dans les tests)
     */
    public AttachmentStorage(Path root) { this.root = root.toAbsolutePath().normalize(); }

    /**
     * Type réel du fichier d'après sa signature, vide s'il n'est ni PDF, ni JPEG, ni PNG.
     *
     * @param file fichier envoyé
     * @return son type réel
     * @throws UncheckedIOException si le fichier ne peut pas être lu
     */
    public static Optional<Kind> detect(UploadedFile file) {
        try (InputStream in = file.open()) {
            byte[] head = in.readNBytes(8);
            for (Kind kind : Kind.values()) {
                if (head.length >= kind.signature.length
                        && Arrays.equals(Arrays.copyOf(head, kind.signature.length), kind.signature)) {
                    return Optional.of(kind);
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier envoyé impossible", e);
        }
    }

    /**
     * Copie le fichier dans le dossier du sinistre et renvoie son chemin relatif (à enregistrer en base).
     *
     * @param claimId identifiant du sinistre
     * @param kind    type réel du fichier
     * @param file    fichier envoyé
     * @return le chemin relatif du fichier, ex. {@code claims/12/<uuid>.pdf}
     * @throws UncheckedIOException si le fichier ne peut pas être écrit
     */
    public String store(Long claimId, Kind kind, UploadedFile file) {
        String relative = "claims/" + claimId + "/" + UUID.randomUUID() + "." + kind.extension();
        Path target = resolve(relative);
        try (InputStream in = file.open()) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
            return relative;
        } catch (IOException e) {
            throw new UncheckedIOException("Enregistrement de la pièce justificative impossible", e);
        }
    }

    /**
     * Chemin absolu d'un fichier stocké ; refuse tout chemin qui sortirait du dossier de stockage.
     *
     * @param relative chemin relatif enregistré en base
     * @return le chemin absolu du fichier
     * @throws IllegalArgumentException si le chemin sort du dossier de stockage (ex. {@code ../})
     */
    public Path resolve(String relative) {
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Chemin de pièce justificative invalide : " + relative);
        }
        return path;
    }

    /**
     * Supprime un fichier stocké sans lever d'erreur (nettoyage après une transaction annulée).
     *
     * @param relative chemin relatif du fichier
     */
    public void deleteQuietly(String relative) {
        try {
            Files.deleteIfExists(resolve(relative));
        } catch (IOException | IllegalArgumentException ignored) {
            // fichier orphelin : sans conséquence pour les données
        }
    }
}
