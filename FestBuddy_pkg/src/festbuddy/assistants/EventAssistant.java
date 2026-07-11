package festbuddy.assistants;

/**
 * Handles questions about events: what is happening, prizes, what to do.
 * Overrides the system instruction with an events focused persona.
 */
public class EventAssistant extends Assistant {

    public EventAssistant() {
        super("EventAssistant");
    }

    @Override
    protected String systemInstruction() {
        return "You are FestBuddy, a friendly college festival assistant. "
                + "You help students discover and understand festival events. "
                + "Be concise, warm and specific about event details.";
    }
}
