package com.assurcy2000.ai;

import java.io.IOException;
import java.util.List;

/**
 * Abstraction d'un client de modèle de langage (LLM) utilisé par l'assistant
 * virtuel de l'espace client.
 * <p>
 * Cette interface découple la couche service ({@code AssistantService}) du
 * fournisseur d'IA concret : on peut ainsi remplacer l'implémentation
 * ({@link GeminiAiClient}) ou la simuler dans les tests sans modifier le
 * reste de l'application.
 *
 * @see GeminiAiClient
 */
public interface AiClient {

    /**
     * Un tour de parole dans l'historique d'une conversation.
     *
     * @param role    auteur du message : {@code "user"} pour le client,
     *                toute autre valeur (par ex. {@code "assistant"}) pour l'IA
     * @param content contenu du message
     */
    record Turn(String role, String content) { }

    /**
     * Envoie une question au modèle et renvoie sa réponse textuelle.
     *
     * @param systemPrompt instructions système qui cadrent le comportement du
     *                     modèle (rôle, ton, contexte du client, règles à respecter)
     * @param history      tours précédents de la conversation, du plus ancien au
     *                     plus récent ; peut être vide mais jamais {@code null}
     * @param question     nouvelle question posée par le client
     * @return le texte de la réponse générée par le modèle, jamais vide
     * @throws IOException            si l'appel au fournisseur échoue, dépasse le
     *                                délai imparti ou renvoie une réponse sans texte
     * @throws NotConfiguredException si le client n'est pas configuré
     *                                (par exemple clé d'API absente)
     */
    String complete(String systemPrompt, List<Turn> history, String question) throws IOException;

    /**
     * Levée lorsque le client d'IA ne peut pas fonctionner faute de
     * configuration (clé d'API manquante, etc.).
     * <p>
     * Exception non vérifiée : elle signale une erreur de déploiement plutôt
     * qu'un incident ponctuel, et permet à l'appelant d'afficher un message
     * dédié (assistant indisponible) distinct d'une erreur réseau.
     */
    class NotConfiguredException extends RuntimeException {

        /**
         * Crée l'exception avec un message expliquant la configuration manquante.
         *
         * @param message description de ce qu'il faut configurer
         */
        public NotConfiguredException(String message) { super(message); }
    }
}
