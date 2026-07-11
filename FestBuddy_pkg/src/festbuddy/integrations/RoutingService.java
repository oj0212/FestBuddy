package festbuddy.integrations;

import festbuddy.model.Document;
import festbuddy.rag.KnowledgeRepository;

import java.util.List;

/**
 * Ties the campus graph and Dijkstra router to the chat. Detects
 * "how do I get from X to Y" style questions, computes the shortest
 * walking route, and formats a reply with the step by step path plus a
 * Google Maps directions link between the two venues' real coordinates.
 */
public class RoutingService {

    private final CampusGraph graph;
    private final DijkstraRouter router;
    private final KnowledgeRepository repository;

    public RoutingService(CampusGraph graph, KnowledgeRepository repository) {
        this.graph = graph;
        this.router = new DijkstraRouter(graph);
        this.repository = repository;
    }

    /** True if the query is asking for a route between two places. */
    public boolean isRouteRequest(String query) {
        String lower = query.toLowerCase();
        boolean hasFromTo = lower.contains("from") && lower.contains("to");
        boolean hasRouteWord = lower.contains("route")
                || lower.contains("shortest")
                || lower.contains("how do i get")
                || lower.contains("how to get")
                || lower.contains("way from");
        return hasFromTo && hasRouteWord;
    }

    /**
     * Handles a route request. Returns a formatted reply, or null if the
     * two endpoints could not be identified.
     */
    public String handleRoute(String query) {
        // split the query at " to " so we resolve the two endpoints separately
        String lower = query.toLowerCase();
        int fromIdx = lower.indexOf("from");
        int toIdx = lower.lastIndexOf(" to ");
        if (fromIdx < 0 || toIdx < 0 || toIdx <= fromIdx) {
            return null;
        }
        String fromText = query.substring(fromIdx + 4, toIdx);
        String toText = query.substring(toIdx + 4);

        String start = graph.resolveNode(fromText);
        String end = graph.resolveNode(toText);
        if (start == null || end == null) {
            return null;
        }
        if (start.equals(end)) {
            return "You are already at " + start + "!";
        }

        DijkstraRouter.Route route = router.shortestPath(start, end);
        if (!route.exists()) {
            return "I could not find a route between " + start + " and " + end + ".";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Shortest walking route from ").append(start)
                .append(" to ").append(end).append(":\n");
        sb.append(String.join("  ->  ", route.getPath()));
        sb.append("\nTotal walking time: about ")
                .append(route.getTotalMinutes()).append(" minutes.");

        String directionsLink = buildDirectionsLink(start, end);
        if (directionsLink != null) {
            sb.append("\n\nOpen in Google Maps:\n").append(directionsLink);
        }
        return sb.toString();
    }

    /**
     * Builds a Google Maps directions URL between the two venues using
     * the coordinates stored in their maps_link. Returns null if either
     * venue has no stored link.
     */
    private String buildDirectionsLink(String start, String end) {
        String startCoord = coordinatesFor(start);
        String endCoord = coordinatesFor(end);
        if (startCoord == null || endCoord == null) {
            return null;
        }
        return "https://www.google.com/maps/dir/?api=1&origin="
                + startCoord + "&destination=" + endCoord + "&travelmode=walking";
    }

    /** Extracts the "lat,lng" from a venue's stored maps_link, or null. */
    private String coordinatesFor(String venueName) {
        List<Document> venues = repository.getByCategory("venue");
        for (Document v : venues) {
            if (v.getTitle().equalsIgnoreCase(venueName) && v.hasMapsLink()) {
                String link = v.getMapsLink();
                int q = link.indexOf("query=");
                if (q >= 0) {
                    return link.substring(q + 6);
                }
            }
        }
        return null;
    }
}
