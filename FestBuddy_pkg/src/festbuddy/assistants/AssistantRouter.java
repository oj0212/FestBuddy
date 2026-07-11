package festbuddy.assistants;

import java.util.List;

/**
 * Chooses which {@link Assistant} subclass should handle a query, based on
 * simple keyword signals. The returned reference is typed as the base
 * class, so the caller invokes {@code buildSystemPrompt} without knowing
 * the concrete type: that is polymorphism at the call site.
 */
public class AssistantRouter {

    private final Assistant eventAssistant = new EventAssistant();
    private final Assistant navigationAssistant = new NavigationAssistant();
    private final Assistant scheduleAssistant = new ScheduleAssistant();

    private static final List<String> NAV_WORDS = List.of(
            "where", "direction", "directions", "how do i get", "reach",
            "located", "location", "map", "navigate", "way to");

    private static final List<String> SCHEDULE_WORDS = List.of(
            "when", "time", "timing", "schedule", "what time", "day",
            "starts", "start", "clash", "overlap");

    /** Returns the best assistant for this query. Defaults to events. */
    public Assistant route(String query) {
        String lower = query.toLowerCase();
        if (matchesAny(lower, NAV_WORDS)) {
            return navigationAssistant;
        }
        if (matchesAny(lower, SCHEDULE_WORDS)) {
            return scheduleAssistant;
        }
        return eventAssistant;
    }

    private boolean matchesAny(String text, List<String> words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
