package ma.emsi.rag;

import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.HuggingFaceTokenCountEstimator;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.pdf.PDFParserConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class IndexationPdf {
    private static final Logger LOG = LoggerFactory.getLogger(IndexationPdf.class);

    private IndexationPdf() {
    }

    static ContentRetriever indexer(String fichier, EmbeddingModel modele) {
        // Les deux supports contiennent du texte : inutile de lancer Tesseract sur les illustrations.
        var config = new PDFParserConfig();
        config.setOcrStrategy(PDFParserConfig.OCR_STRATEGY.NO_OCR);
        var contexte = new ParseContext();
        contexte.set(PDFParserConfig.class, config);
        var parseur = new ApacheTikaDocumentParser(null, null, null, () -> contexte, false);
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
