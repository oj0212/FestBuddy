package festbuddy.integrations;

import festbuddy.model.Document;
import festbuddy.rag.KnowledgeRepository;

import java.util.List;

/**
 * Simulated Maps integration (slide 6). Instead of calling the real
 * Google Maps API, it looks up walking directions from the venues in the
 * knowledge base. The behaviour the user sees, "how do I get to X",
 * is identical, with none of the OAuth and billing fragility.
 */
public class NavigationService {

    private final KnowledgeRepository repository;

    public NavigationService(KnowledgeRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns directions for the venue whose name best matches the query,
     * or null if no venue is recognised.
     */
    public String getDirections(String query) {
        String lower = query.toLowerCase();
        List<Document> venues = repository.getByCategory("venue");
        for (Document venue : venues) {
            if (lower.contains(venue.getTitle().toLowerCase())) {
                return "Directions to " + venue.getTitle() + ": " + venue.getContent();
            }
        }
        return null;
    }
}
