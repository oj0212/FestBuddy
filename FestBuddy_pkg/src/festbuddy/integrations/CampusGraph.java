package festbuddy.integrations;

import festbuddy.exceptions.KnowledgeBaseException;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Task 2: models the campus as a weighted undirected graph. Each venue is
 * a node; each walkable path between two venues is an edge weighted by
 * walking minutes. Loaded from campus_graph.csv.
 *
 * Demonstrates: collections (HashMap adjacency list), generics, file I/O,
 * inner class as a data holder. Used by {@link DijkstraRouter}.
 */
public class CampusGraph {

    /** One weighted edge to a neighbouring venue. Inner data holder. */
    public static class Edge {
        final String to;
        final int minutes;

        Edge(String to, int minutes) {
            this.to = to;
            this.minutes = minutes;
        }

        public String getTo() {
            return to;
        }

        public int getMinutes() {
            return minutes;
        }
    }

    // node name -> list of edges leaving that node
    private final Map<String, List<Edge>> adjacency = new HashMap<>();

    /** Loads the graph from the given CSV file. Edges are undirected. */
    public void load(String csvPath) throws KnowledgeBaseException {
        Path file = Path.of(csvPath);
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {           // skip header
                    first = false;
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 3) {
                    continue;          // skip malformed rows
                }
                String from = parts[0].trim();
                String to = parts[1].trim();
                int minutes;
                try {
                    minutes = Integer.parseInt(parts[2].trim());
                } catch (NumberFormatException e) {
                    continue;          // skip rows with bad weights
                }
                // undirected: add the edge in both directions
                addEdge(from, to, minutes);
                addEdge(to, from, minutes);
            }
        } catch (Exception e) {
            throw new KnowledgeBaseException(
                    "Could not read campus graph: " + file, e);
        }
    }

    private void addEdge(String from, String to, int minutes) {
        adjacency.computeIfAbsent(from, k -> new ArrayList<>())
                .add(new Edge(to, minutes));
    }

    public List<Edge> neighbours(String node) {
        return adjacency.getOrDefault(node, new ArrayList<>());
    }

    public Set<String> nodes() {
        return adjacency.keySet();
    }

    public boolean hasNode(String node) {
        return adjacency.containsKey(node);
    }

    /**
     * Resolves a free text mention to an actual node name by case
     * insensitive containment, so "main gate" matches "Main Gate".
     * Returns null if nothing matches.
     */
    public String resolveNode(String text) {
        String lower = text.toLowerCase();
        // prefer the longest matching name (so "Main Stage" beats "Main")
        String best = null;
        Set<String> ordered = new LinkedHashSet<>(adjacency.keySet());
        for (String node : ordered) {
            if (lower.contains(node.toLowerCase())) {
                if (best == null || node.length() > best.length()) {
                    best = node;
                }
            }
        }
        return best;
    }
}
