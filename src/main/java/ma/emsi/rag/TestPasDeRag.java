package ma.emsi.rag;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.service.AiServices;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class TestPasDeRag {
    private static final Logger LOG = LoggerFactory.getLogger(TestPasDeRag.class);

    // QueryRouter personnalisé "pas de RAG" assisté par IA (voir IA.md)
    static class RouteurPasDeRag implements QueryRouter {
        private static final PromptTemplate PROMPT = PromptTemplate.from("""
                Le document fourni est un cours sur l’intelligence artificielle, l’apprentissage
                automatique, les réseaux de neurones et les modèles de langage.
                Est-ce que la requête '{{query}}' porte sur l’IA ou le contenu du document fourni ?
                Réponds uniquement par "oui", "non" ou "peut-être", sans guillemets ni explication.
                Une simple salutation appelle "non". En cas de doute, réponds "peut-être".
                """);

        private final ChatModel modele;
        private final ContentRetriever retriever;

        RouteurPasDeRag(ChatModel modele, ContentRetriever retriever) {
            this.modele = modele;
            this.retriever = retriever;
        }

        @Override
        public List<ContentRetriever> route(Query query) {
            var prompt = PROMPT.apply(Map.of("query", query.text()));
            String decision = modele.chat(prompt.text()).strip();
            if ("non".equalsIgnoreCase(decision)) {
                LOG.info("Décision du routeur = non → réponse sans RAG");
                return List.of();
            }
            // Dans le doute, on consulte le cours pour ne pas manquer un passage utile.
            LOG.info("Décision du routeur = {} → recherche dans ml.pdf", decision);
            return List.of(retriever);
        }
    }

    public static void main(String[] args) {
        String cle = System.getenv("GEMINI_KEY");
        if (cle == null || cle.isBlank()) {
            throw new IllegalStateException("Définissez la variable d'environnement GEMINI_KEY.");
        }

        var retriever = IndexationPdf.indexer("ml.pdf", new BgeSmallEnV15QuantizedEmbeddingModel());
        var gemini = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.1-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        var augmentor = DefaultRetrievalAugmentor.builder()
                .queryRouter(new RouteurPasDeRag(gemini, retriever))
                .build();
        Assistant assistant = AiServices.builder(Assistant.class)
                .chatModel(gemini)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .retrievalAugmentor(augmentor)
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
