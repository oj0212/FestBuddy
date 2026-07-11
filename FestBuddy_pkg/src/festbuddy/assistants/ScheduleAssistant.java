package festbuddy.assistants;

/**
 * Handles questions about timings, schedules and what is on when.
 * Overrides the system instruction with a schedule focused persona.
 */
public class ScheduleAssistant extends Assistant {

    public ScheduleAssistant() {
        super("ScheduleAssistant");
    }

    @Override
    protected String systemInstruction() {
        return "You are FestBuddy, a college festival schedule assistant. "
                + "You help students with event timings and daily schedules. "
                + "Always state days and times clearly and note any clashes.";
    }
}
