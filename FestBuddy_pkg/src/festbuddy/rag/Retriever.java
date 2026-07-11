package festbuddy.rag;

import festbuddy.model.Document;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The "R" in RAG. Ranks knowledge base documents by how well they match
 * a user query using TF-IDF weighting with cosine similarity, then
 * returns the top k as grounding context for the LLM.
 *
 * TF-IDF in one line: words that appear often in a document (TF) but
 * rarely across the whole knowledge base (IDF) are the most informative,
 * so they get the most weight when matching a query to a document.
 *
 * Demonstrates: collections, generics, a custom scored data holder as an
 * inner class, and lambda based sorting.
 */
public class Retriever {

    private final KnowledgeRepository repository;

    // idf[word] = inverse document frequency weight for that word
    private final Map<String, Double> idf = new HashMap<>();

    // precomputed TF-IDF vector for every document, aligned with repo order
    private final List<Map<String, Double>> documentVectors = new ArrayList<>();

    public Retriever(KnowledgeRepository repository) {
        this.repository = repository;
        buildIndex();
    }

    /**
     * A document paired with its similarity score to the current query.
     * Inner class used purely as a small typed data holder (slide notes:
     * "inner classes for data holders").
     */
    public static class ScoredDocument {
        private final Document document;
        private final double score;

        ScoredDocument(Document document, double score) {
            this.document = document;
            this.score = score;
        }

        public Document getDocument() {
            return document;
        }

        public double getScore() {
            return score;
        }
    }

    /** Builds the IDF table and each document's TF-IDF vector once at startup. */
    private void buildIndex() {
        List<Document> docs = repository.getAllDocuments();
        int totalDocs = docs.size();

        // document frequency: in how many documents does each word appear
        Map<String, Integer> docFrequency = new HashMap<>();
        for (Document doc : docs) {
            Set<String> uniqueWords = new HashSet<>(tokenize(doc.searchableText()));
            for (String word : uniqueWords) {
                docFrequency.merge(word, 1, Integer::sum);
            }
        }

        // idf(word) = ln(totalDocs / docFrequency(word)) + 1
        for (Map.Entry<String, Integer> entry : docFrequency.entrySet()) {
            double value = Math.log((double) totalDocs / entry.getValue()) + 1.0;
            idf.put(entry.getKey(), value);
        }

        // build each document's weighted vector
        for (Document doc : docs) {
            documentVectors.add(buildVector(tokenize(doc.searchableText())));
        }
    }

    /**
     * Returns the top {@code k} documents most similar to the query,
     * highest score first. Documents with a zero score (no shared terms)
     * are dropped so the LLM is never fed irrelevant context.
     */
    public List<ScoredDocument> retrieve(String query, int k) {
        Map<String, Double> queryVector = buildVector(tokenize(query));
        List<Document> docs = repository.getAllDocuments();

        List<ScoredDocument> scored = new ArrayList<>();
        for (int i = 0; i < docs.size(); i++) {
            double score = cosineSimilarity(queryVector, documentVectors.get(i));
            if (score > 0.0) {
                scored.add(new ScoredDocument(docs.get(i), score));
            }
        }

        // lambda based sort, descending by score
        scored.sort((a, b) -> Double.compare(b.score, a.score));

        return scored.subList(0, Math.min(k, scored.size()));
    }

    /** Splits text into lowercased word tokens, dropping punctuation. */
    private List<String> tokenize(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9 ]", " ");
        List<String> tokens = new ArrayList<>();
        for (String token : cleaned.split("\\s+")) {
            if (token.length() > 1) {   // drop single chars and blanks
                tokens.add(token);
            }
        }
        return tokens;
    }

    /** Builds a TF-IDF weighted vector (word -> weight) from tokens. */
    private Map<String, Double> buildVector(List<String> tokens) {
        Map<String, Integer> termFrequency = new HashMap<>();
        for (String token : tokens) {
            termFrequency.merge(token, 1, Integer::sum);
        }
        Map<String, Double> vector = new HashMap<>();
        for (Map.Entry<String, Integer> entry : termFrequency.entrySet()) {
            double weight = entry.getValue() * idf.getOrDefault(entry.getKey(), 1.0);
            vector.put(entry.getKey(), weight);
        }
        return vector;
    }

    /** Standard cosine similarity between two sparse word vectors. */
    private double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        // iterate over the smaller map for the dot product
        Map<String, Double> smaller = a.size() < b.size() ? a : b;
        Map<String, Double> larger = smaller == a ? b : a;

        double dot = 0.0;
        for (Map.Entry<String, Double> entry : smaller.entrySet()) {
            Double other = larger.get(entry.getKey());
            if (other != null) {
                dot += entry.getValue() * other;
            }
        }
        double magA = magnitude(a);
        double magB = magnitude(b);
        if (magA == 0.0 || magB == 0.0) {
            return 0.0;
        }
        return dot / (magA * magB);
    }

    private double magnitude(Map<String, Double> vector) {
        double sum = 0.0;
        for (double value : vector.values()) {
            sum += value * value;
        }
        return Math.sqrt(sum);
    }
}
