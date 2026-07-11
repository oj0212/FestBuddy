package festbuddy.integrations;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Calendar integration (Task 3). When the event has a known schedule, it
 * writes a real .ics calendar file the user can open in Google, Apple or
 * Outlook Calendar to add the event with one click. When no schedule is
 * known, it falls back to appending a plain reminder line.
 *
 * Demonstrates file I/O with try-with-resources and building a standard
 * file format (iCalendar) by hand.
 */
public class CalendarService {

    private final Path reminderFile;
    private final Path icsDir;
    private final EventSchedule schedule;

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    // iCalendar timestamp format, e.g. 20260315T180000
    private static final DateTimeFormatter ICS =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    public CalendarService(String reminderFilePath, String icsDirPath,
                           EventSchedule schedule) {
        this.reminderFile = Path.of(reminderFilePath);
        this.icsDir = Path.of(icsDirPath);
        this.schedule = schedule;
    }

    /**
     * Handles a reminder request. If the subject matches a scheduled
     * event, writes an .ics file and tells the user where it is. Otherwise
     * appends a plain reminder line.
     */
    public String addReminder(String subject) {
        EventSchedule.Entry entry = schedule == null ? null : schedule.find(subject);
        if (entry != null) {
            String path = writeIcsFile(entry);
            if (path != null) {
                return "I have created a calendar file for " + entry.getName()
                        + " (" + entry.getStart().format(STAMP) + " at "
                        + entry.getVenue() + ").\n"
                        + "Open this file to add it to your calendar:\n" + path;
            }
        }
        return appendPlainReminder(subject);
    }

    /** Writes a standard .ics file for the event and returns its path. */
    private String writeIcsFile(EventSchedule.Entry e) {
        try {
            Files.createDirectories(icsDir);
            String safeName = e.getName().replaceAll("[^a-zA-Z0-9]", "_");
            Path file = icsDir.resolve(safeName + ".ics");

            String uid = safeName + "-" + System.currentTimeMillis() + "@festbuddy";
            String now = LocalDateTime.now().format(ICS);

            StringBuilder sb = new StringBuilder();
            sb.append("BEGIN:VCALENDAR\r\n");
            sb.append("VERSION:2.0\r\n");
            sb.append("PRODID:-//FestBuddy//Festival Assistant//EN\r\n");
            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:").append(uid).append("\r\n");
            sb.append("DTSTAMP:").append(now).append("\r\n");
            sb.append("DTSTART:").append(e.getStart().format(ICS)).append("\r\n");
            sb.append("DTEND:").append(e.getEnd().format(ICS)).append("\r\n");
            sb.append("SUMMARY:").append(e.getName()).append("\r\n");
            sb.append("LOCATION:").append(e.getVenue()).append("\r\n");
            sb.append("DESCRIPTION:Festival event added via FestBuddy\r\n");
            sb.append("END:VEVENT\r\n");
            sb.append("END:VCALENDAR\r\n");

            try (BufferedWriter w = Files.newBufferedWriter(
                    file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                w.write(sb.toString());
            }
            return file.toAbsolutePath().toString();
        } catch (IOException ex) {
            return null;
        }
    }

    /** Fallback: append a plain reminder line to the reminders file. */
    private String appendPlainReminder(String subject) {
        String line = "[" + LocalDateTime.now().format(STAMP) + "] Reminder set: "
                + subject + System.lineSeparator();
        try (BufferedWriter writer = Files.newBufferedWriter(
                reminderFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(line);
        } catch (IOException e) {
            return "Sorry, I could not save that reminder right now.";
        }
        return "Done. I have saved a reminder for: " + subject;
    }
}
