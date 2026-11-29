package com.assurcy2000.ai;

import com.google.genai.Client;
import com.google.genai.gaos.models.interactions.CreateModelInteraction;
import com.google.genai.gaos.models.interactions.GenerationConfig;
import com.google.genai.gaos.models.interactions.Interaction;
import com.google.genai.gaos.models.interactions.InteractionsInput;
import com.google.genai.gaos.models.interactions.Model;
import com.google.genai.gaos.models.interactions.ModelOutputStep;
import com.google.genai.gaos.models.interactions.TextContent;
import com.google.genai.gaos.models.interactions.ThinkingLevel;
import com.google.genai.gaos.models.operations.CreateInteractionRequestBody;

import com.assurcy2000.util.AppConfig;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Implémentation de {@link AiClient} qui s'appuie sur l'API Gemini de Google
 * (SDK {@code com.google.genai}, API « Interactions »).
 * <p>
 * <b>Configuration</b> — lue par {@link AppConfig} (variable d'environnement, sinon
 * {@code db.properties} / {@code config.properties}) :
 * <ul>
 *   <li>{@code GEMINI_API_KEY} / {@code gemini.api.key} : clé d'API (obligatoire) ;</li>
 *   <li>{@code GEMINI_MODEL} / {@code gemini.model} : modèle à utiliser
 *       (facultatif, {@value #DEFAULT_MODEL} par défaut).</li>
 * </ul>
 * <p>
 * Le client Gemini est créé au premier message puis réutilisé pour les suivants ;
 * {@link #close()} le ferme à l'arrêt de l'application (AssistantServlet.destroy).
 * Chaque appel envoie le prompt système et la conversation sous forme de transcript
 * texte, puis attend la réponse au plus {@value #TIMEOUT_SECONDS} secondes.
 *
 * @see AiClient
 */
public class GeminiAiClient implements AiClient, AutoCloseable {

    /** Modèle utilisé lorsqu'aucun modèle n'est configuré. */
    private static final String DEFAULT_MODEL = "gemini-3.1-flash-lite";
    /** Durée max d'un appel à Gemini ; au-delà, la servlet renvoie une erreur. */
    private static final long TIMEOUT_SECONDS = 25;

    /** Client Gemini partagé par tous les appels ; créé au premier message (voir client()). */
    private Client client;

    /**
     * {@inheritDoc}
     * <p>
     * L'historique et la question sont fusionnés en un seul texte (voir
     * {@link #transcript(List, String)}) ; le modèle est appelé avec un niveau
     * de réflexion « low » pour limiter la latence. L'appel est exécuté de
     * façon asynchrone afin de pouvoir lui imposer un délai maximal.
     *
     * @throws NotConfiguredException si aucune clé d'API Gemini n'est définie
     * @throws IOException            si Gemini ne répond pas dans les
     *                                {@value #TIMEOUT_SECONDS} secondes, si l'appel
     *                                échoue ou si la réponse ne contient aucun texte
     */
    @Override
    public String complete(String systemPrompt, List<Turn> history, String question) throws IOException {
        Client client = client();
        try {
            CreateModelInteraction params = CreateModelInteraction.builder() // construit les paramètres de la requête
                    .model(Model.of(AppConfig.geminiModel().orElse(DEFAULT_MODEL))) // Lit le modèle configuré ou par défault
                    .systemInstruction(systemPrompt) // instructions qui cadrent le comportement de l'assistant (rôle, ton, contexte du client)
                    .input(InteractionsInput.of(transcript(history, question))) // texte envoyé au modèle, transcript() assemble l'historique et nouvelle question en une seule chaîne
                    .generationConfig(GenerationConfig.builder() // construit la config de génération
                            .thinkingLevel(ThinkingLevel.of("low")) // niveau de réflexion à "low"
                            .build())
                    .build();

            // Appel exécuté dans un autre thread pour pouvoir l'interrompre après TIMEOUT_SECONDS.
            Interaction interaction = CompletableFuture // contiendra la réponse de Gemini
                    .supplyAsync(() -> { // lance l'appel dans un autre thread
                        try {
                            return client.interactions.create(CreateInteractionRequestBody.of(params)).interaction().get(); // envoie la requête à Gemini et récupère l'Interaction
                        } catch (Exception e) {
                            throw new CompletionException(e);
                        }
                    })
                    .get(TIMEOUT_SECONDS, TimeUnit.SECONDS); // attend la réponse selon le timeout max choisie, sinon TimeoutException
            String text = extractText(interaction); // Récupère le texte de la réponse de Gemini
            if (text.isBlank()) {
                throw new IOException("Réponse sans texte (steps="
                        + interaction.steps().map(List::size).orElse(0) + ")."); // nombre d'étapes reçues (0 si aucune)
            }
            return text;
        } catch (TimeoutException e) {
            throw new IOException("Gemini n'a pas répondu en " + TIMEOUT_SECONDS + " s.", e);
        } catch (Exception e) {
            throw new IOException("Appel à Gemini échoué : " + e.getMessage(), e);
        }
    }

    /**
     * Extrait le texte de la réponse du modèle.
     * <p>
     * Concatène les contenus textuels de toutes les étapes de sortie du modèle
     * ({@link ModelOutputStep}) ; si aucune n'en contient, se rabat sur
     * {@code outputText} de l'interaction.
     *
     * @param interaction interaction renvoyée par l'API Gemini
     * @return le texte de la réponse, ou une chaîne vide s'il n'y en a pas
     */
    private static String extractText(Interaction interaction) {
        StringBuilder sb = new StringBuilder();
        for (var step : interaction.steps().orElse(List.of())) { // parcourt les étapes de la réponse (liste vide si aucune)
            if (step instanceof ModelOutputStep out) { // garde seulement les étapes produites par le modèle
                for (var content : out.content().orElse(List.of())) { // parcourt les contenus de l'étape (liste vide si aucun)
                    if (content instanceof TextContent text) sb.append(text.text().orElse("")); // ajoute le contenu s'il s'agit de texte
                }
            }
        }
        return sb.length() > 0 ? sb.toString() : interaction.outputText().orElse(""); // texte trouvé, sinon outputText, sinon chaîne vide
    }

    /**
     * Construit le texte envoyé au modèle à partir de l'historique et de la
     * nouvelle question.
     * <p>
     * Chaque tour est préfixé par « Client : » (rôle {@code "user"}) ou
     * « Assistant : » (tout autre rôle), puis la question est ajoutée à la fin
     * sous l'intitulé « Nouvelle question du client ».
     *
     * @param history  tours précédents, du plus ancien au plus récent (peut être vide)
     * @param question nouvelle question du client
     * @return le transcript complet à transmettre au modèle
     */
    private static String transcript(List<Turn> history, String question) {
        StringBuilder sb = new StringBuilder();
        if (!history.isEmpty()) { // ajoute l'historique seulement s'il y a des messages précédents
            sb.append("Historique de la conversation (du plus ancien au plus récent) :\n"); // en-tête de l'historique
            for (Turn turn : history) { // parcourt chaque message précédent
                sb.append("user".equals(turn.role()) ? "Client : " : "Assistant : ") // préfixe selon l'auteur du message
                        .append(turn.content()).append('\n'); // ajoute le message puis un retour à la ligne
            }
            sb.append('\n'); // ligne vide pour séparer l'historique de la nouvelle question
        }
        return sb.append("Nouvelle question du client : ").append(question).toString(); // ajoute la question et renvoie le texte complet
    }

    /**
     * Client Gemini, créé une seule fois au premier appel (la clé ne change pas pendant que l'application tourne).
     *
     * @throws NotConfiguredException si aucune clé d'API Gemini n'est définie
     */
    private synchronized Client client() {
        if (client == null) {
            String apiKey = AppConfig.geminiApiKey().orElseThrow(() -> new NotConfiguredException(
                    "Clé Gemini absente : définir GEMINI_API_KEY (variable d'environnement) ou gemini.api.key dans db.properties."));
            client = Client.builder().apiKey(apiKey).build();
        }
        return client;
    }

    /** Ferme le client Gemini s'il a été créé (appelé à l'arrêt de l'application). */
    @Override
    public synchronized void close() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
                // arrêt de l'application : rien d'autre à faire
            }
            client = null;
        }
    }
}
