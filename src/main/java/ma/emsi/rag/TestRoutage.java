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
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.pdf.PDFParserConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

// Cette partie (routage intelligent) a été assistée par IA (voir IA.md)
public class TestRoutage {
    private static final Logger LOG = LoggerFactory.getLogger(TestRoutage.class);

    public static void main(String[] args) {
        String cle = System.getenv("GEMINI_KEY");
        if (cle == null || cle.isBlank()) {
            throw new IllegalStateException("Définissez la variable d'environnement GEMINI_KEY.");
        }

        EmbeddingModel modele = new BgeSmallEnV15QuantizedEmbeddingModel();
        ContentRetriever retrieverIA = indexer("ml.pdf", modele);
        ContentRetriever retrieverSQL = indexer("sql.pdf", modele);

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

    private static ContentRetriever indexer(String fichier, EmbeddingModel modele) {
        // Les deux supports contiennent du texte : inutile de lancer Tesseract sur les illustrations.
        var config = new PDFParserConfig();
        config.setOcrStrategy(PDFParserConfig.OCR_STRATEGY.NO_OCR);
        var contexte = new ParseContext();
        contexte.set(PDFParserConfig.class, config);
        var parseur = new ApacheTikaDocumentParser(null, null, null, () -> contexte);
        var document = ClassPathDocumentLoader.loadDocument(fichier, parseur);
        var splitter = DocumentSplitters.recursive(300, 30, new HuggingFaceTokenCountEstimator());
        var segments = splitter.split(document);

        // Chaque appel crée un magasin indépendant, même si le modèle est partagé.
        var magasin = new InMemoryEmbeddingStore<TextSegment>();
        magasin.addAll(modele.embedAll(segments).content(), segments);
        LOG.info("Indexation de {} terminée ({} segments)", fichier, segments.size());

        var retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(magasin)
                .embeddingModel(modele)
                .maxResults(2)
                .minScore(0.5)
                .build();

        return requete -> {
            var passages = retriever.retrieve(requete);
            LOG.info("Routage vers {} ({} passages retenus)", fichier, passages.size());
            return passages;
        };
    }
}
