package festbuddy.rag;

import festbuddy.exceptions.KnowledgeBaseException;
import festbuddy.model.Document;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In memory store of every {@link Document} in the knowledge base.
 * Loads all four CSV files through the {@link DocumentManager} and keeps
 * them grouped by category. Demonstrates the collections framework and
 * generics (Map&lt;String, List&lt;Document&gt;&gt;).
 */
public class KnowledgeRepository {

    private final DocumentManager documentManager;

    // category name -> documents in that category
    private final Map<String, List<Document>> byCategory = new LinkedHashMap<>();

    // flat list of everything, for the retriever to scan
    private final List<Document> allDocuments = new ArrayList<>();

    public KnowledgeRepository(DocumentManager documentManager) {
        this.documentManager = documentManager;
    }

    /**
     * Loads the four standard knowledge files. Called once at startup.
     *
     * @throws KnowledgeBaseException if any required file cannot be read
     */
    public void load() throws KnowledgeBaseException {
        addCategory("event", documentManager.loadFile("events.csv", "event"));
        addCategory("faq", documentManager.loadFile("faqs.csv", "faq"));
        addCategory("venue", documentManager.loadFile("venues.csv", "venue"));
        // announcements are optional: absence should not crash the app
        try {
            addCategory("announcement",
                    documentManager.loadFile("announcements.csv", "announcement"));
        } catch (KnowledgeBaseException e) {
            // no announcements yet is a normal state, not an error
            byCategory.putIfAbsent("announcement", new ArrayList<>());
        }
    }

    private void addCategory(String category, List<Document> docs) {
        byCategory.put(category, docs);
        allDocuments.addAll(docs);
    }

    /** All documents across every category (read only view). */
    public List<Document> getAllDocuments() {
        return Collections.unmodifiableList(allDocuments);
    }

    /** Documents in one category, or an empty list if none. */
    public List<Document> getByCategory(String category) {
        return byCategory.getOrDefault(category, Collections.emptyList());
    }

    public int size() {
        return allDocuments.size();
    }
}
