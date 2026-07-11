package festbuddy.assistants;

/**
 * Handles questions about getting to venues and locations.
 * Overrides the system instruction with a navigation focused persona.
 */
public class NavigationAssistant extends Assistant {

    public NavigationAssistant() {
        super("NavigationAssistant");
    }

    @Override
    protected String systemInstruction() {
        return "You are FestBuddy, a college festival navigation guide. "
                + "You help students find venues and give clear walking "
                + "directions. Be concise and mention landmarks and walking times.";
    }
}
