package ma.emsi.rag;

import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.HuggingFaceTokenCountEstimator;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * RAG naïf décomposé en deux phases. On indexe le cours une seule fois,
 * puis on récupère les passages utiles à chaque question posée à Gemini.
 */
public class RagNaif {
    public static void main(String[] args) {
        String cle = System.getenv("GEMINI_KEY");
        if (cle == null || cle.isBlank()) {
            throw new IllegalStateException("Définissez la variable d'environnement GEMINI_KEY.");
        }

        // Phase 1 : ingestion du support de cours
        var document = ClassPathDocumentLoader.loadDocument("ml.pdf", new ApacheTikaDocumentParser());
        var splitter = DocumentSplitters.recursive(300, 30, new HuggingFaceTokenCountEstimator());
        var segments = splitter.split(document);

        EmbeddingModel modele = new BgeSmallEnV15QuantizedEmbeddingModel();
        var embeddings = modele.embedAll(segments).content();
        var magasin = new InMemoryEmbeddingStore<TextSegment>();
        magasin.addAll(embeddings, segments);
        System.out.println(segments.size() + " segments indexés.");

        // Phase 2 : récupération des passages et conversation
        var retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(magasin)
                .embeddingModel(modele)
                .maxResults(2)
                .minScore(0.5)
                .build();

        // Bonus : dans les logs de GoogleGenAiChatModel, repérer « Request » puis « messages ».
        // Dans le dernier UserMessage, « Answer using the following information: »
        // sépare la question des extraits du cours récupérés par le retriever.
        var gemini = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.1-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        Assistant assistant = AiServices.builder(Assistant.class)
                .chatModel(gemini)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .contentRetriever(retriever)
                .build();

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.println("Posez votre question (fin pour quitter).");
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
