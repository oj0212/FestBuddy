package festbuddy.integrations;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads structured event timings from event_schedule.csv so the calendar
 * feature can create real .ics files with valid start and end times.
 * Kept separate from the RAG knowledge base so retrieval is unaffected.
 */
public class EventSchedule {

    /** One scheduled event. Inner data holder. */
    public static class Entry {
        final String name;
        final LocalDateTime start;
        final int durationMinutes;
        final String venue;

        Entry(String name, LocalDateTime start, int durationMinutes, String venue) {
            this.name = name;
            this.start = start;
            this.durationMinutes = durationMinutes;
            this.venue = venue;
        }

        public String getName() { return name; }
        public LocalDateTime getStart() { return start; }
        public LocalDateTime getEnd() { return start.plusMinutes(durationMinutes); }
        public String getVenue() { return venue; }
    }

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Map<String, Entry> byName = new LinkedHashMap<>();

    public void load(String csvPath) {
        Path file = Path.of(csvPath);
        if (!Files.exists(file)) {
            return;   // schedule is optional; absence just disables .ics timing
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) { first = false; continue; }
                if (line.isBlank()) continue;
                String[] p = line.split(",");
                if (p.length < 4) continue;
                try {
                    LocalDateTime start = LocalDateTime.parse(p[1].trim(), FMT);
                    int dur = Integer.parseInt(p[2].trim());
                    Entry e = new Entry(p[0].trim(), start, dur, p[3].trim());
                    byName.put(p[0].trim().toLowerCase(), e);
                } catch (Exception ignored) {
                    // skip malformed rows
                }
            }
        } catch (Exception ignored) {
            // best effort load
        }
    }

    /** Finds the scheduled event whose name the text mentions, or null. */
    public Entry find(String text) {
        String lower = text.toLowerCase();
        Entry best = null;
        for (Map.Entry<String, Entry> e : byName.entrySet()) {
            if (lower.contains(e.getKey())) {
                if (best == null || e.getKey().length() > best.name.length()) {
                    best = e.getValue();
                }
            }
        }
        return best;
    }
}
