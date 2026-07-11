package festbuddy.integrations;

import festbuddy.model.Document;
import festbuddy.rag.KnowledgeRepository;

import java.util.List;

/**
 * Task 4: real Google Maps location links. When the user asks for the
 * location link of a venue, this finds the matching venue in the
 * knowledge base and returns its stored Google Maps URL. Pure data
 * lookup, no API call, no key, no cost.
 */
public class LocationService {

    private final KnowledgeRepository repository;

    public LocationService(KnowledgeRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns a ready to send reply with the venue's Google Maps link, or
     * null if no venue in the query has a link.
     */
    public String getLocationLink(String query) {
        String lower = query.toLowerCase();
        List<Document> venues = repository.getByCategory("venue");
        for (Document venue : venues) {
            if (lower.contains(venue.getTitle().toLowerCase()) && venue.hasMapsLink()) {
                return "Here is the location of " + venue.getTitle() + " on Google Maps:\n"
                        + venue.getMapsLink();
            }
        }
        return null;
    }

    /**
     * True if the query is asking for a shareable location link rather
     * than walking directions.
     */
    public boolean isLinkRequest(String query) {
        String lower = query.toLowerCase();
        return lower.contains("link") || lower.contains("google map")
                || lower.contains("share") && lower.contains("location")
                || lower.contains("pin") || lower.contains("location of");
    }
}
