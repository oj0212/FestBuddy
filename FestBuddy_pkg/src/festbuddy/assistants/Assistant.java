package festbuddy.assistants;

import festbuddy.model.Document;

import java.util.List;

/**
 * Abstract base of the assistant hierarchy (slide 7). Every specialised
 * assistant shares the ability to build a grounding prompt from retrieved
 * documents (inherited behaviour) but decides for itself how to frame the
 * instructions to the LLM (polymorphism through {@link #systemInstruction}).
 *
 * This is the "class hierarchy" on slide 7 made real:
 *   Assistant -> EventAssistant, NavigationAssistant, ScheduleAssistant
 */
public abstract class Assistant {

    private final String name;

    protected Assistant(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /**
     * The persona and rules for this assistant, sent as the system prompt.
     * Each subclass overrides this: that is the polymorphism.
     */
    protected abstract String systemInstruction();

    /**
     * Builds the full system prompt: the subclass instruction followed by
     * the retrieved festival facts the model must ground its answer in.
     * Shared (inherited) by all subclasses, so retrieval formatting lives
     * in exactly one place.
     */
    public String buildSystemPrompt(List<Document> context) {
        StringBuilder sb = new StringBuilder();
        sb.append(systemInstruction());
        sb.append("\n\nUse ONLY the following festival information to answer. ");
        sb.append("If the answer is not present, say you do not have that ");
        sb.append("information and suggest visiting the Help Desk.\n\n");
        sb.append("FESTIVAL INFORMATION:\n");
        if (context.isEmpty()) {
            sb.append("(no relevant information found)\n");
        } else {
            int i = 1;
            for (Document doc : context) {
                sb.append(i++).append(". ")
                        .append(doc.getTitle()).append(" - ")
                        .append(doc.getContent()).append("\n");
            }
        }
        return sb.toString();
    }
}
