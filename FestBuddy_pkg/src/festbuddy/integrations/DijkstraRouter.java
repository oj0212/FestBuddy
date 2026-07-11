package festbuddy.integrations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Task 2: computes the shortest walking route between two campus venues
 * using Dijkstra's algorithm. Maps directly to Track 3 of the handout
 * ("Shortest path for volunteer dispatch - Dijkstra").
 *
 * Demonstrates: a real graph algorithm, PriorityQueue (min-heap),
 * HashMap for distances and predecessors, and path reconstruction.
 */
public class DijkstraRouter {

    private final CampusGraph graph;

    public DijkstraRouter(CampusGraph graph) {
        this.graph = graph;
    }

    /** Result of a routing query: the ordered path and total minutes. */
    public static class Route {
        private final List<String> path;
        private final int totalMinutes;

        Route(List<String> path, int totalMinutes) {
            this.path = path;
            this.totalMinutes = totalMinutes;
        }

        public List<String> getPath() {
            return path;
        }

        public int getTotalMinutes() {
            return totalMinutes;
        }

        public boolean exists() {
            return !path.isEmpty();
        }
    }

    /** A node paired with its current known distance, ordered for the heap. */
    private static class NodeDist implements Comparable<NodeDist> {
        final String node;
        final int dist;

        NodeDist(String node, int dist) {
            this.node = node;
            this.dist = dist;
        }

        @Override
        public int compareTo(NodeDist other) {
            return Integer.compare(this.dist, other.dist);
        }
    }

    /**
     * Runs Dijkstra from {@code start} to {@code end}. Returns a Route
     * with the path and total walking time, or an empty Route if either
     * node is unknown or unreachable.
     */
    public Route shortestPath(String start, String end) {
        if (!graph.hasNode(start) || !graph.hasNode(end)) {
            return new Route(new ArrayList<>(), 0);
        }

        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        for (String node : graph.nodes()) {
            dist.put(node, Integer.MAX_VALUE);
        }
        dist.put(start, 0);

        PriorityQueue<NodeDist> queue = new PriorityQueue<>();
        queue.add(new NodeDist(start, 0));

        while (!queue.isEmpty()) {
            NodeDist current = queue.poll();
            if (current.node.equals(end)) {
                break;                    // reached the destination
            }
            if (current.dist > dist.get(current.node)) {
                continue;                 // stale queue entry, skip
            }
            for (CampusGraph.Edge edge : graph.neighbours(current.node)) {
                int newDist = dist.get(current.node) + edge.minutes;
                if (newDist < dist.get(edge.to)) {
                    dist.put(edge.to, newDist);
                    previous.put(edge.to, current.node);
                    queue.add(new NodeDist(edge.to, newDist));
                }
            }
        }

        if (dist.get(end) == Integer.MAX_VALUE) {
            return new Route(new ArrayList<>(), 0);   // unreachable
        }
        return new Route(reconstructPath(previous, start, end), dist.get(end));
    }

    /** Walks the predecessor map backwards to build the path start -> end. */
    private List<String> reconstructPath(Map<String, String> previous,
                                         String start, String end) {
        List<String> path = new ArrayList<>();
        String node = end;
        while (node != null) {
            path.add(node);
            if (node.equals(start)) {
                break;
            }
            node = previous.get(node);
        }
        Collections.reverse(path);
        return path;
    }
}
