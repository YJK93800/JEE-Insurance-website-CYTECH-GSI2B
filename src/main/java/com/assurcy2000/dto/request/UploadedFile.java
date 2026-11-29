package com.assurcy2000.dto.request;

import java.io.IOException;
import java.io.InputStream;

/**
 * Fichier envoyé par un formulaire multipart, sans dépendre de l'API Servlet :
 * la servlet le construit à partir d'un {@code Part}, les tests à partir d'un tableau d'octets.
 *
 * @param name   nom donné par le navigateur (non fiable)
 * @param size   taille en octets
 * @param opener ouvre un nouveau flux sur le contenu du fichier
 */
public record UploadedFile(String name, long size, Opener opener) {

    @FunctionalInterface
    /** Fonction qui ouvre un flux sur le contenu du fichier. */
    public interface Opener {
        /**
         * @return un nouveau flux sur le contenu du fichier
         * @throws IOException si le contenu ne peut pas être lu
         */
        InputStream open() throws IOException;
    }

    /**
     * Ouvre un nouveau flux sur le contenu ; peut être appelé plusieurs fois (vérification
     * du type, puis copie).
     *
     * @return un nouveau flux sur le contenu du fichier
     * @throws IOException si le contenu ne peut pas être lu
     */
    public InputStream open() throws IOException {
        return opener.open();
    }
}
