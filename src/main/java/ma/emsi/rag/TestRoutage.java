package ma.emsi.rag;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.service.AiServices;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

// Cette partie (routage intelligent) a été assistée par IA (voir IA.md)
public class TestRoutage {

    public static void main(String[] args) {
        String cle = System.getenv("GEMINI_KEY");
        if (cle == null || cle.isBlank()) {
            throw new IllegalStateException("Définissez la variable d'environnement GEMINI_KEY.");
        }

        EmbeddingModel modele = new BgeSmallEnV15QuantizedEmbeddingModel();
        ContentRetriever retrieverIA = IndexationPdf.indexer("ml.pdf", modele);
        ContentRetriever retrieverSQL = IndexationPdf.indexer("sql.pdf", modele);

        var gemini = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.1-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        // La première réponse de Gemini contient les numéros des sources à consulter.
        // LinkedHashMap garde le même ordre dans le prompt de routage (1 = IA, 2 = SQL).
        Map<ContentRetriever, String> sources = new LinkedHashMap<>();
        sources.put(retrieverIA, "Cours d’intelligence artificielle et d’apprentissage automatique : "
                + "perceptron, réseaux de neurones, transformeurs, modèles de langage et RAG.");
        sources.put(retrieverSQL, "Cours de bases de données relationnelles et de SQL sous Oracle : "
                + "requêtes SELECT, jointures, GROUP BY, modification des données et transactions.");

        var routeur = new LanguageModelQueryRouter(gemini, sources);
        var augmentor = DefaultRetrievalAugmentor.builder()
                .queryRouter(routeur)
                .build();

        Assistant assistant = AiServices.builder(Assistant.class)
                .chatModel(gemini)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .retrievalAugmentor(augmentor)
                .build();

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.println("Posez une question sur l’IA ou le SQL (fin pour quitter).");
            while (scanner.hasNextLine()) {
                String question = scanner.nextLine().strip();
                if ("fin".equalsIgnoreCase(question)) {
                    break;
                }
                if (!question.isBlank()) {
                    System.out.println("Assistant : " + assistant.chat(question));
                }
            }
        }
    }
}
