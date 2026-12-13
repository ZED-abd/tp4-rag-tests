package ma.emsi.rag;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.WebSearchContentRetriever;
import dev.langchain4j.rag.query.router.DefaultQueryRouter;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.web.search.tavily.TavilyWebSearchEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

// Recherche Web avec Tavily et routage intelligent assistés par IA (voir IA.md)
public class TestAvecWeb {
    private static final Logger LOG = LoggerFactory.getLogger(TestAvecWeb.class);

    public static void main(String[] args) {
        var gemini = GoogleGenAiChatModel.builder()
                .apiKey(cle("GEMINI_KEY"))
                .modelName("gemini-3.1-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        var tavily = TavilyWebSearchEngine.builder()
                .apiKey(cle("TAVILY_API_KEY"))
                .build();
        var web = WebSearchContentRetriever.builder()
                .webSearchEngine(tavily)
                .maxResults(2)
                .build();
        var pdf = IndexationPdf.indexer("ml.pdf", new BgeSmallEnV15QuantizedEmbeddingModel());

        boolean comparer = args.length > 0 && "--defaut".equals(args[0]);
        Assistant assistant = creerAssistant(gemini, pdf, web, comparer);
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

    static Assistant creerAssistant(ChatModel modele, ContentRetriever pdf,
                                    ContentRetriever web, boolean comparer) {
        ContentRetriever rechercheWeb = requete -> {
            LOG.info("Routage vers le Web (Tavily)");
            var resultats = web.retrieve(requete);
            LOG.info("Nombre de résultats Tavily : {}", resultats.size());
            return resultats;
        };

        // Avec --defaut, on reproduit le problème : chaque question interroge les deux sources.
        QueryRouter routeur = comparer
                ? new DefaultQueryRouter(pdf, rechercheWeb)
                : routeurIntelligent(modele, pdf, rechercheWeb);
        LOG.info("Routeur actif : {}", routeur.getClass().getSimpleName());
        var augmentor = DefaultRetrievalAugmentor.builder()
                .queryRouter(routeur)
                .build();

        return AiServices.builder(Assistant.class)
                .chatModel(modele)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                // Les extraits d'un tour précédent ne doivent pas polluer une réponse Web.
                .storeRetrievedContentInChatMemory(false)
                .retrievalAugmentor(augmentor)
                .build();
    }

    private static QueryRouter routeurIntelligent(ChatModel modele, ContentRetriever pdf,
                                                  ContentRetriever web) {
        Map<ContentRetriever, String> sources = new LinkedHashMap<>();
        sources.put(pdf, "Support ml.pdf sur l’IA, l’apprentissage automatique, les réseaux de "
                + "neurones, les transformeurs, les modèles de langage et le RAG.");
        sources.put(web, "Recherche Web pour les autres sujets, les informations récentes "
                + "et les compléments externes au cours.");

        // La LinkedHashMap garantit que le PDF porte le numéro 1 et le Web le numéro 2.
        var prompt = PromptTemplate.from("""
                Choisis les sources utiles pour répondre à la question.
                {{options}}
                Réponds uniquement par 1, 2 ou 1,2 selon ces règles :
                - 1 si le support suffit pour répondre.
                - 2 si la question est hors sujet pour le support ou nécessite seulement le Web.
                - 1,2 si la réponse nécessite à la fois le cours et des informations externes.
                Question : {{query}}
                """);
        return LanguageModelQueryRouter.builder()
                .chatModel(modele)
                .retrieverToDescription(sources)
                .promptTemplate(prompt)
                .build();
    }

    private static String cle(String nom) {
        String valeur = System.getenv(nom);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Définissez la variable d'environnement " + nom);
        }
        return valeur;
    }
}
